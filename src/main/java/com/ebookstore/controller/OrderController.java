package com.ebookstore.controller;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.security.AuthInterceptor;
import com.ebookstore.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders & Checkout", description = "Checkout, payment, order history, buy-again, and cancellation")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    @Operation(summary = "Checkout shopping cart into an order", description = "Creates an order from current cart items with delivery address and optional gift point redemption.")
    public ResponseEntity<OrderDto> checkout(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @Valid @RequestBody CheckoutRequest req) {
        OrderDto order = orderService.checkout(userId, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @PostMapping("/{id}/pay")
    @Operation(summary = "Pay for an order", description = "Submits payment (Credit Card, Debit Card, or Gift Points) to confirm purchase and earn loyalty points.")
    public ResponseEntity<OrderDto> pay(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long id,
            @Valid @RequestBody PaymentRequest req) {
        OrderDto order = orderService.pay(userId, id, req);
        return ResponseEntity.ok(order);
    }

    @GetMapping
    @Operation(summary = "Get user order history", description = "Retrieves all past orders sorted by newest first with cancellation eligibility.")
    public ResponseEntity<List<OrderDto>> getOrders(@RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId) {
        return ResponseEntity.ok(orderService.getOrders(userId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order details", description = "Retrieves detailed order information including items, address, status, and payment summary.")
    public ResponseEntity<OrderDto> getOrder(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrder(userId, id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an order", description = "Cancels an order within 48 hours of purchase, restoring stock and gift points.")
    public ResponseEntity<OrderDto> cancelOrder(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long id) {
        OrderDto order = orderService.cancelOrder(userId, id);
        return ResponseEntity.ok(order);
    }

    @PostMapping("/{id}/buy-again")
    @Operation(summary = "Buy order items again", description = "Adds items from a previous order into the current shopping cart.")
    public ResponseEntity<CartDto> buyAgain(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long id) {
        CartDto cart = orderService.buyAgain(userId, id);
        return ResponseEntity.ok(cart);
    }

    @GetMapping("/buy-again-items")
    @Operation(summary = "Get previously purchased products", description = "Returns a list of books the user previously purchased for quick reordering.")
    public ResponseEntity<List<ProductDto>> getPurchasedProducts(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId) {
        return ResponseEntity.ok(orderService.getPurchasedProducts(userId));
    }
}
