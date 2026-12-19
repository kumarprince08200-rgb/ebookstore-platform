package com.ebookstore.dto;

import com.ebookstore.model.OrderStatus;
import com.ebookstore.model.PaymentMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Request/response DTOs. */
public final class Dtos {
    private Dtos() {}

    // ---- auth ----
    public record RegisterRequest(@NotBlank String name, @NotBlank @Email String email,
                                  @NotBlank @Size(min = 6, max = 100) String password) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record UserDto(Long id, String name, String email, int giftPoints) {}
    public record AuthResponse(String token, UserDto user) {}

    // ---- catalogue ----
    public record CategoryDto(Long id, String name) {}
    public record BrandDto(Long id, String name) {}
    public record ProductDto(Long id, String title, String author, String description, BigDecimal price,
                             int stock, boolean inStock, CategoryDto category, BrandDto brand,
                             LocalDate estimatedDelivery) {}

    // ---- cart ----
    public record CartItemRequest(@NotNull Long productId, @Min(0) @Max(99) int quantity) {}
    public record CartItemDto(ProductDto product, int quantity, BigDecimal lineTotal) {}
    public record CartDto(List<CartItemDto> items, BigDecimal subtotal, int totalQuantity) {}

    // ---- addresses ----
    public record AddressRequest(@NotBlank String fullName, @NotBlank String line1, String line2,
                                 @NotBlank String city, @NotBlank String state,
                                 @NotBlank String postalCode, @NotBlank String country) {}
    public record AddressDto(Long id, String fullName, String line1, String line2, String city, String state,
                             String postalCode, String country) {}

    // ---- orders ----
    public record CheckoutRequest(@NotNull Long addressId, @Min(0) Integer pointsToRedeem) {}
    public record PaymentRequest(@NotNull PaymentMethod method, String cardNumber, String cardHolder,
                                 String expiry, String cvv) {}
    public record OrderItemDto(ProductDto product, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record OrderDto(Long id, OrderStatus status, PaymentMethod paymentMethod, List<OrderItemDto> items,
                           AddressDto address, BigDecimal subtotal, int pointsRedeemed, BigDecimal discount,
                           BigDecimal total, int pointsEarned, LocalDateTime createdAt, LocalDateTime paidAt,
                           LocalDateTime cancelledAt, LocalDate estimatedDelivery, boolean cancellable,
                           String message) {}

    public record ErrorResponse(int status, String error, String message) {}
}
