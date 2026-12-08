package com.servicehub.api.v1;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static com.servicehub.api.v1.MarketplaceDtos.*;

@Repository
class MarketplaceStore {
    static final String OFFERINGS = """
            SELECT s.*, u.full_name AS provider_name
            FROM services s JOIN users u ON u.id = s.provider_id
            """;
    static final String ORDERS = """
            SELECT r.*, s.title AS service_title, s.provider_id, u.full_name AS client_name
            FROM service_requests r
            JOIN services s ON s.id = r.service_id
            JOIN users u ON u.id = r.client_id
            """;
    static final String REVIEWS = """
            SELECT v.*, r.service_id, u.full_name AS reviewer_name
            FROM reviews v
            JOIN service_requests r ON r.id = v.request_id
            JOIN users u ON u.id = v.reviewer_id
            """;

    private final JdbcClient db;

    MarketplaceStore(JdbcClient db) {
        this.db = db;
    }

    JdbcClient.StatementSpec sql(String sql) {
        return db.sql(sql);
    }

    Optional<Credentials> credentials(String email) {
        return db.sql("SELECT id, email, password_hash, role, active FROM users WHERE email = :email")
                .param("email", email).query(Credentials.class).optional();
    }

    User user(long id) {
        return db.sql("SELECT id, full_name, email, role, phone, bio, avatar_url, active, created_at, updated_at "
                + "FROM users WHERE id = :id")
                .param("id", id).query(User.class).optional().orElseThrow(() -> missing("Usuário"));
    }

    Offering offering(long id) {
        return db.sql(OFFERINGS + " WHERE s.id = :id")
                .param("id", id).query(Offering.class).optional().orElseThrow(() -> missing("Serviço"));
    }

    Order order(long id) {
        return db.sql(ORDERS + " WHERE r.id = :id")
                .param("id", id).query(Order.class).optional().orElseThrow(() -> missing("Ordem"));
    }

    Review review(long id) {
        return db.sql(REVIEWS + " WHERE v.id = :id")
                .param("id", id).query(Review.class).optional().orElseThrow(() -> missing("Avaliação"));
    }

    void lockOrder(long id) {
        db.sql("SELECT id FROM service_requests WHERE id = :id FOR UPDATE")
                .param("id", id).query(Long.class).optional().orElseThrow(() -> missing("Ordem"));
    }

    long insert(JdbcClient.StatementSpec statement) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        statement.update(key, "id");
        return key.getKey().longValue();
    }

    static org.springframework.web.ErrorResponseException missing(String resource) {
        return MarketplaceProblems.problem(org.springframework.http.HttpStatus.NOT_FOUND,
                "not-found", resource + " não encontrado.");
    }
}
