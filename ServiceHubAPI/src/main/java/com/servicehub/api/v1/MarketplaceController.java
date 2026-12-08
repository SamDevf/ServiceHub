package com.servicehub.api.v1;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;

import static com.servicehub.api.v1.MarketplaceDtos.*;

@RestController
@RequestMapping("/api/v1")
class MarketplaceController {
    private final MarketplaceService marketplace;

    MarketplaceController(MarketplaceService marketplace) {
        this.marketplace = marketplace;
    }

    @GetMapping("/info")
    Map<String, String> info() {
        return Map.of("status", "OK", "version", "1.0", "message", "ServiceHub API disponível.");
    }

    @PostMapping("/auth/register")
    ResponseEntity<User> register(@Valid @RequestBody Register body) {
        User user = marketplace.register(body);
        return created("/users/", user.id(), user);
    }

    @PostMapping("/auth/login")
    Token login(@Valid @RequestBody Login body) {
        return marketplace.login(body);
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/auth/me")
    User me(@AuthenticationPrincipal Actor user) {
        return marketplace.user(user.id(), user);
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/users/{id}")
    User user(@PathVariable long id, @AuthenticationPrincipal Actor caller) {
        return marketplace.user(id, caller);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/services")
    ResponseEntity<Offering> publish(@Valid @RequestBody Publish body, @AuthenticationPrincipal Actor provider) {
        Offering offering = marketplace.publish(body, provider);
        return created("/services/", offering.id(), offering);
    }

    @GetMapping("/services")
    Page<Offering> offerings(@RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return marketplace.offerings(page, size);
    }

    @GetMapping("/services/{id}")
    Offering offering(@PathVariable long id, @AuthenticationPrincipal Actor caller) {
        return marketplace.offering(id, caller);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/service-requests")
    ResponseEntity<Order> hire(@Valid @RequestBody Hire body, @AuthenticationPrincipal Actor customer) {
        Order order = marketplace.hire(body, customer);
        return created("/service-requests/", order.id(), order);
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/service-requests/{id}")
    Order order(@PathVariable long id, @AuthenticationPrincipal Actor caller) {
        return marketplace.order(id, caller);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PatchMapping("/service-requests/{id}/status")
    Order changeStatus(@PathVariable long id, @Valid @RequestBody ChangeStatus body,
            @AuthenticationPrincipal Actor caller) {
        return marketplace.changeStatus(id, body.status(), caller);
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/service-requests/{id}/reviews")
    ResponseEntity<Review> rate(@PathVariable long id, @Valid @RequestBody Rate body,
            @AuthenticationPrincipal Actor caller) {
        Review review = marketplace.rate(id, body, caller);
        return created("/reviews/", review.id(), review);
    }

    @GetMapping("/services/{id}/reviews")
    Page<Review> reviews(@PathVariable long id, @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return marketplace.reviews(id, page, size);
    }

    @GetMapping("/reviews/{id}")
    Review review(@PathVariable long id) {
        return marketplace.review(id);
    }

    private static <T> ResponseEntity<T> created(String resource, long id, T body) {
        return ResponseEntity.created(URI.create("/api/v1" + resource + id)).body(body);
    }
}
