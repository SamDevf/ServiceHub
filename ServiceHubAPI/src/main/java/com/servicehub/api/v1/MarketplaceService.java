package com.servicehub.api.v1;

import org.apache.commons.text.StringEscapeUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import static com.servicehub.api.v1.MarketplaceDtos.*;
import static com.servicehub.api.v1.MarketplaceProblems.problem;
import static org.springframework.http.HttpStatus.*;

@Service
class MarketplaceService {
    private final MarketplaceStore store;
    private final PasswordEncoder passwords;
    private final MarketplaceTokens tokens;
    private final String dummyHash;

    MarketplaceService(MarketplaceStore store, PasswordEncoder passwords, MarketplaceTokens tokens) {
        this.store = store;
        this.passwords = passwords;
        this.tokens = tokens;
        this.dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
    }

    @Transactional
    public User register(Register registration) {
        if (registration.role() == Role.ADMIN || !passwordFits(registration.password())) {
            throw problem(BAD_REQUEST, "validation-error", "Cadastro inválido: confira o papel e o tamanho da senha.");
        }
        try {
            long id = store.insert(store.sql("""
                    INSERT INTO users (full_name, email, password_hash, role)
                    VALUES (:name, :email, :hash, :role)
                    """).param("name", registration.fullName().trim()).param("email", email(registration.email()))
                    .param("hash", passwords.encode(registration.password())).param("role", registration.role().name()));
            return store.user(id);
        } catch (DuplicateKeyException ex) {
            throw problem(CONFLICT, "email-already-registered", "Este e-mail já está cadastrado.");
        }
    }

    public Token login(Login login) {
        Credentials account = store.credentials(email(login.email())).orElse(null);
        String hash = account == null ? dummyHash : account.passwordHash();
        boolean matches = passwordFits(login.password()) && passwords.matches(login.password(), hash);
        if (!matches || account == null || !account.active()) {
            throw problem(UNAUTHORIZED, "unauthorized", "Credenciais inválidas.");
        }
        return tokens.issue(account);
    }

    public User user(long id, Actor caller) {
        if (id != caller.id() && caller.role() != Role.ADMIN) {
            throw forbidden();
        }
        return store.user(id);
    }

    @Transactional
    public Offering publish(Publish publication, Actor provider) {
        long id = store.insert(store.sql("""
                INSERT INTO services (title, description, price, category, provider_id)
                VALUES (:title, :description, :price, :category, :provider)
                """).param("title", publication.title().trim())
                .param("description", StringEscapeUtils.escapeHtml4(publication.description()))
                .param("price", publication.price()).param("category", publication.category().name())
                .param("provider", provider.id()));
        return store.offering(id);
    }

    public Offering offering(long id, Actor caller) {
        Offering offering = store.offering(id);
        if (!offering.active() && (caller == null
                || (caller.id() != offering.providerId() && caller.role() != Role.ADMIN))) {
            throw MarketplaceStore.missing("Serviço");
        }
        return offering;
    }

    public Page<Offering> offerings(int page, int size) {
        long total = store.sql("SELECT COUNT(*) FROM services WHERE active = TRUE").query(Long.class).single();
        List<Offering> content = store.sql(MarketplaceStore.OFFERINGS + """
                 WHERE s.active = TRUE ORDER BY s.id LIMIT :size OFFSET :offset
                """).param("size", size).param("offset", (long) page * size).query(Offering.class).list();
        return new Page<>(content, page, size, total);
    }

    @Transactional
    public Order hire(Hire hire, Actor customer) {
        Offering service = store.offering(hire.serviceId());
        if (!service.active() || service.providerId() == customer.id()) {
            throw problem(CONFLICT, "service-unavailable", "O serviço está inativo ou pertence a você.");
        }
        long id = store.insert(store.sql("""
                INSERT INTO service_requests (service_id, client_id, total_price, scheduled_at, notes)
                VALUES (:service, :client, :price, :scheduled, :notes)
                """).param("service", service.id()).param("client", customer.id()).param("price", service.price())
                .param("scheduled", hire.scheduledAt()).param("notes", StringEscapeUtils.escapeHtml4(hire.notes())));
        return store.order(id);
    }

    public Order order(long id, Actor caller) {
        Order order = store.order(id);
        if (order.clientId() != caller.id() && order.providerId() != caller.id() && caller.role() != Role.ADMIN) {
            throw forbidden();
        }
        return order;
    }

    @Transactional
    public Order changeStatus(long id, Status next, Actor caller) {
        store.lockOrder(id);
        Order current = store.order(id);
        boolean canCancel = next == Status.CANCELLED && current.clientId() == caller.id();
        if (current.providerId() != caller.id() && !canCancel) {
            throw forbidden();
        }
        if (!current.status().canMoveTo(next)) {
            throw problem(CONFLICT, "invalid-transition",
                    "Não é possível mudar de %s para %s.".formatted(current.status(), next));
        }
        store.sql("UPDATE service_requests SET status = :status, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
                .param("status", next.name()).param("id", id).update();
        return store.order(id);
    }

    @Transactional
    public Review rate(long id, Rate rating, Actor caller) {
        store.lockOrder(id);
        Order order = store.order(id);
        if (order.clientId() != caller.id()) {
            throw forbidden();
        }
        if (order.status() != Status.COMPLETED) {
            throw problem(CONFLICT, "order-not-completed", "Só é possível avaliar uma ordem concluída.");
        }
        try {
            long reviewId = store.insert(store.sql("""
                    INSERT INTO reviews (request_id, reviewer_id, rating, comment)
                    VALUES (:request, :reviewer, :rating, :comment)
                    """).param("request", id).param("reviewer", caller.id()).param("rating", rating.rating())
                    .param("comment", StringEscapeUtils.escapeHtml4(rating.comment())));
            return store.review(reviewId);
        } catch (DuplicateKeyException ex) {
            throw problem(CONFLICT, "already-reviewed", "A ordem já tem uma avaliação.");
        }
    }

    public Page<Review> reviews(long serviceId, int page, int size) {
        offering(serviceId, null);
        long total = store.sql("""
                SELECT COUNT(*) FROM reviews v JOIN service_requests r ON r.id = v.request_id
                WHERE r.service_id = :service
                """).param("service", serviceId).query(Long.class).single();
        List<Review> content = store.sql(MarketplaceStore.REVIEWS + """
                 WHERE r.service_id = :service ORDER BY v.id LIMIT :size OFFSET :offset
                """).param("service", serviceId).param("size", size).param("offset", (long) page * size)
                .query(Review.class).list();
        return new Page<>(content, page, size, total);
    }

    public Review review(long id) {
        return store.review(id);
    }

    static ErrorResponseException forbidden() {
        return problem(FORBIDDEN, "forbidden", "Você não tem permissão para esta operação.");
    }

    private static String email(String input) {
        return input.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean passwordFits(String input) {
        return input.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
