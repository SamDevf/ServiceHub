package com.servicehub.api.v1;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

final class MarketplaceDtos {

    private MarketplaceDtos() {
    }

    enum Role { CLIENT, PROVIDER, ADMIN }

    enum Status {
        PENDING, ACCEPTED, IN_PROGRESS, COMPLETED, CANCELLED;

        boolean canMoveTo(Status next) {
            return switch (this) {
                case PENDING -> next == ACCEPTED || next == CANCELLED;
                case ACCEPTED -> next == IN_PROGRESS || next == CANCELLED;
                case IN_PROGRESS -> next == COMPLETED;
                case COMPLETED, CANCELLED -> false;
            };
        }
    }

    enum Category {
        LIMPEZA, DIARISTA, ENCANAMENTO, ELETRICA, JARDINAGEM, PINTURA, MARCENARIA,
        PEDREIRO, DEDETIZACAO, AR_CONDICIONADO, CHAVEIRO, MONTAGEM_MOVEIS, MUDANCA,
        SUPORTE_TECNICO, MANUTENCAO_COMPUTADORES, DESENVOLVIMENTO_SOFTWARE,
        REDES_E_INFRAESTRUTURA, SEGURANCA_DIGITAL, RECUPERACAO_DE_DADOS, CONSULTORIA_TI, OUTROS
    }

    record Register(@NotBlank @Size(min = 2, max = 100) String fullName,
                    @NotBlank @Email @Size(max = 255) String email,
                    @NotBlank @Size(min = 8, max = 72) @Pattern(regexp = "^(?=.*[A-Z])(?=.*[0-9]).+$")
                    String password, @NotNull Role role) {}

    record Login(@NotBlank @Email @Size(max = 255) String email, @NotBlank @Size(max = 72) String password) {}

    record Token(String accessToken, String tokenType, long expiresIn) {}

    record User(long id, String fullName, String email, Role role, String phone, String bio, String avatarUrl,
                boolean active, LocalDateTime createdAt, LocalDateTime updatedAt) {}

    record Credentials(long id, String email, String passwordHash, Role role, boolean active) {}
    record Actor(long id, Role role) {}

    record Publish(@NotBlank @Size(min = 3, max = 150) String title, @Size(max = 2000) String description,
                   @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal price,
                   @NotNull Category category) {}

    record Offering(long id, String title, String description, BigDecimal price, Category category, boolean active,
                    long providerId, String providerName, LocalDateTime createdAt, LocalDateTime updatedAt) {}

    record Hire(@NotNull @Positive Long serviceId, @Future LocalDateTime scheduledAt,
                @Size(max = 1000) String notes) {}

    record ChangeStatus(@NotNull Status status) {}

    record Order(long id, long serviceId, String serviceTitle, long clientId, String clientName, long providerId,
                 Status status, BigDecimal totalPrice, LocalDateTime scheduledAt, String notes,
                 LocalDateTime createdAt, LocalDateTime updatedAt) {}

    record Rate(@NotNull @Min(1) @Max(5) Integer rating, @Size(max = 1000) String comment) {}

    record Review(long id, long requestId, long serviceId, long reviewerId, String reviewerName, int rating,
                  String comment, LocalDateTime createdAt) {}

    record Page<T>(List<T> content, int number, int size, long totalElements, long totalPages) {
        Page(List<T> content, int number, int size, long totalElements) {
            this(content, number, size, totalElements, (totalElements + size - 1) / size);
        }
    }
}
