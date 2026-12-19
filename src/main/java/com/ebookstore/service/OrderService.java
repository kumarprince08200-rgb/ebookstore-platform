package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.exception.ApiException;
import com.ebookstore.model.*;
import com.ebookstore.repository.Repositories.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final AddressRepository addressRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CartService cartService;

    private final BigDecimal pointsToDollarRatio;
    private final BigDecimal pointsEarnedPerDollar;

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        AddressRepository addressRepository,
                        CartItemRepository cartItemRepository,
                        ProductRepository productRepository,
                        UserRepository userRepository,
                        CartService cartService,
                        @Value("${app.loyalty.points-to-dollar-ratio:0.01}") BigDecimal pointsToDollarRatio,
                        @Value("${app.loyalty.points-earned-per-dollar:0.1}") BigDecimal pointsEarnedPerDollar) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.addressRepository = addressRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.cartService = cartService;
        this.pointsToDollarRatio = pointsToDollarRatio;
        this.pointsEarnedPerDollar = pointsEarnedPerDollar;
    }

    public OrderDto checkout(Long userId, CheckoutRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User"));

        Address address = addressRepository.findById(req.addressId())
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> ApiException.badRequest("Invalid delivery address"));

        List<CartItem> cartItems = cartItemRepository.findByUserIdOrderById(userId);
        if (cartItems.isEmpty()) {
            throw ApiException.badRequest("Cart is empty");
        }

        // Validate stock and calculate totals
        BigDecimal subtotal = BigDecimal.ZERO;
        int maxDeliveryDays = 1;

        for (CartItem ci : cartItems) {
            Product product = ci.getProduct();
            if (product.getStock() < ci.getQuantity()) {
                throw ApiException.badRequest("Insufficient stock for book: " + product.getTitle()
                        + " (available: " + product.getStock() + ", requested: " + ci.getQuantity() + ")");
            }
            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()));
            subtotal = subtotal.add(lineTotal);
            if (product.getDeliveryDays() > maxDeliveryDays) {
                maxDeliveryDays = product.getDeliveryDays();
            }
        }

        int pointsToRedeem = req.pointsToRedeem() != null ? Math.max(0, req.pointsToRedeem()) : 0;
        if (pointsToRedeem > user.getGiftPoints()) {
            throw ApiException.badRequest("Cannot redeem " + pointsToRedeem + " points. You currently have " + user.getGiftPoints() + " points.");
        }

        BigDecimal discount = BigDecimal.valueOf(pointsToRedeem).multiply(pointsToDollarRatio).setScale(2, RoundingMode.HALF_UP);
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }

        BigDecimal total = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);

        // Create Order
        Order order = new Order();
        order.setUser(user);
        order.setAddress(address);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(subtotal);
        order.setPointsRedeemed(pointsToRedeem);
        order.setDiscount(discount);
        order.setTotal(total);
        order.setCreatedAt(LocalDateTime.now());
        order.setEstimatedDelivery(LocalDate.now().plusDays(maxDeliveryDays));

        // Create OrderItems and decrease stock
        for (CartItem ci : cartItems) {
            Product product = ci.getProduct();
            product.setStock(product.getStock() - ci.getQuantity());
            productRepository.save(product);

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(product);
            oi.setQuantity(ci.getQuantity());
            oi.setUnitPrice(product.getPrice());
            order.getItems().add(oi);
        }

        Order savedOrder = orderRepository.save(order);

        // Clear cart
        cartItemRepository.deleteByUserId(userId);

        return toOrderDto(savedOrder, "Order created successfully. Please proceed to payment.");
    }

    public OrderDto pay(Long userId, Long orderId, PaymentRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User"));

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("Order"));

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.badRequest("Order cannot be paid. Current status: " + order.getStatus());
        }

        if (req.method() == PaymentMethod.GIFT_POINTS) {
            // Need gift points to cover remaining total
            int requiredPoints = order.getTotal().divide(pointsToDollarRatio, 0, RoundingMode.CEILING).intValue();
            int totalPointsNeeded = order.getPointsRedeemed() + requiredPoints;
            if (user.getGiftPoints() < totalPointsNeeded) {
                throw ApiException.badRequest("Insufficient gift points to complete payment. Required: " + totalPointsNeeded + ", Available: " + user.getGiftPoints());
            }
            order.setPointsRedeemed(totalPointsNeeded);
            order.setDiscount(order.getSubtotal());
            order.setTotal(BigDecimal.ZERO);
            user.setGiftPoints(user.getGiftPoints() - totalPointsNeeded);
        } else {
            // Credit / Debit card validation
            if (req.cardNumber() == null || req.cardNumber().trim().length() < 13) {
                throw ApiException.badRequest("Invalid card number");
            }
            if (req.expiry() == null || req.expiry().trim().isEmpty()) {
                throw ApiException.badRequest("Invalid card expiry date");
            }
            if (req.cvv() == null || req.cvv().trim().length() < 3) {
                throw ApiException.badRequest("Invalid CVV");
            }

            // Deduct redeemed points
            if (order.getPointsRedeemed() > 0) {
                user.setGiftPoints(Math.max(0, user.getGiftPoints() - order.getPointsRedeemed()));
            }

            // Earn gift points on cash/card payment
            int pointsEarned = order.getTotal().multiply(pointsEarnedPerDollar).intValue();
            order.setPointsEarned(pointsEarned);
            user.setGiftPoints(user.getGiftPoints() + pointsEarned);
        }

        userRepository.save(user);

        order.setPaymentMethod(req.method());
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(LocalDateTime.now());

        Order saved = orderRepository.save(order);
        return toOrderDto(saved, "Payment confirmed! Thank you for your purchase.");
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toOrderDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDto getOrder(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("Order"));
        return toOrderDto(order);
    }

    public OrderDto cancelOrder(Long userId, Long orderId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User"));

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("Order"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw ApiException.badRequest("Order is already cancelled");
        }

        if (!isCancellable(order)) {
            throw ApiException.badRequest("Order cannot be cancelled. Orders can only be cancelled within 48 hours of purchase.");
        }

        // Restore stock
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);
        }

        // Refund points
        int currentPoints = user.getGiftPoints();
        if (order.getPointsRedeemed() > 0) {
            currentPoints += order.getPointsRedeemed();
        }
        if (order.getPointsEarned() > 0) {
            currentPoints = Math.max(0, currentPoints - order.getPointsEarned());
        }
        user.setGiftPoints(currentPoints);
        userRepository.save(user);

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        Order saved = orderRepository.save(order);

        return toOrderDto(saved, "Order cancelled successfully. Product stock and gift points have been restored.");
    }

    public CartDto buyAgain(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> ApiException.notFound("Order"));

        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            if (product.getStock() > 0) {
                int addQty = Math.min(item.getQuantity(), product.getStock());
                cartService.addToCart(userId, new CartItemRequest(product.getId(), addQty));
            }
        }

        return cartService.getCart(userId);
    }

    @Transactional(readOnly = true)
    public List<ProductDto> getPurchasedProducts(Long userId) {
        List<Long> productIds = orderItemRepository.findPurchasedProductIds(userId);
        if (productIds.isEmpty()) {
            return List.of();
        }
        return productRepository.findAllById(productIds).stream()
                .map(CatalogueService::toProductDto)
                .toList();
    }

    private boolean isCancellable(Order order) {
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return false;
        }
        LocalDateTime refTime = order.getPaidAt() != null ? order.getPaidAt() : order.getCreatedAt();
        return refTime.isAfter(LocalDateTime.now().minusHours(48));
    }

    public OrderDto toOrderDto(Order order) {
        return toOrderDto(order, null);
    }

    public OrderDto toOrderDto(Order order, String message) {
        List<OrderItemDto> itemDtos = order.getItems().stream().map(oi -> {
            ProductDto pDto = CatalogueService.toProductDto(oi.getProduct());
            BigDecimal lineTotal = oi.getUnitPrice().multiply(BigDecimal.valueOf(oi.getQuantity()));
            return new OrderItemDto(pDto, oi.getQuantity(), oi.getUnitPrice(), lineTotal);
        }).toList();

        AddressDto addressDto = AddressService.toAddressDto(order.getAddress());
        boolean cancellable = isCancellable(order);

        return new OrderDto(
                order.getId(),
                order.getStatus(),
                order.getPaymentMethod(),
                itemDtos,
                addressDto,
                order.getSubtotal(),
                order.getPointsRedeemed(),
                order.getDiscount(),
                order.getTotal(),
                order.getPointsEarned(),
                order.getCreatedAt(),
                order.getPaidAt(),
                order.getCancelledAt(),
                order.getEstimatedDelivery(),
                cancellable,
                message
        );
    }
}
