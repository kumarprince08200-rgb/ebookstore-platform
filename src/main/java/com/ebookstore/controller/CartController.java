package com.ebookstore.controller;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.security.AuthInterceptor;
import com.ebookstore.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@Tag(name = "Cart", description = "Shopping cart management")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "Get current user's shopping cart", description = "Returns cart items, subtotal, and total quantity.")
    public ResponseEntity<CartDto> getCart(@RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId) {
        return ResponseEntity.ok(cartService.getCart(userId));
    }

    @PostMapping
    @Operation(summary = "Add or update item in shopping cart", description = "Adds a book to the cart or increments its quantity.")
    public ResponseEntity<CartDto> addToCart(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @Valid @RequestBody CartItemRequest req) {
        return ResponseEntity.ok(cartService.addToCart(userId, req));
    }

    @PutMapping("/items/{productId}")
    @Operation(summary = "Update cart item quantity", description = "Sets the exact quantity of a product in the cart. Set to 0 to remove.")
    public ResponseEntity<CartDto> updateCartItem(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long productId,
            @RequestParam int quantity) {
        return ResponseEntity.ok(cartService.updateCartItem(userId, productId, quantity));
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Remove item from cart", description = "Deletes a specific product line item from the cart.")
    public ResponseEntity<CartDto> removeFromCart(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long productId) {
        return ResponseEntity.ok(cartService.removeFromCart(userId, productId));
    }

    @DeleteMapping
    @Operation(summary = "Clear shopping cart", description = "Removes all items from the user's shopping cart.")
    public ResponseEntity<Void> clearCart(@RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId) {
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }
}
