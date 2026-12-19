package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.exception.ApiException;
import com.ebookstore.model.*;
import com.ebookstore.repository.Repositories.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CartService cartService;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository,
                orderItemRepository,
                addressRepository,
                cartItemRepository,
                productRepository,
                userRepository,
                cartService,
                new BigDecimal("0.01"), // 100 points = $1.00
                new BigDecimal("0.1")   // 1 point per $10 spent
        );
    }

    private User mockUser(Long id, int points) {
        User u = new User();
        try {
            var f = User.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(u, id);
        } catch (Exception ignored) {}
        u.setName("Alex");
        u.setEmail("alex@example.com");
        u.setGiftPoints(points);
        return u;
    }

    private Product mockProduct(Long id, String title, BigDecimal price, int stock) {
        Product p = new Product();
        try {
            var f = Product.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(p, id);
        } catch (Exception ignored) {}
        p.setTitle(title);
        p.setAuthor("Author");
        p.setPrice(price);
        p.setStock(stock);
        p.setDeliveryDays(3);
        p.setCategory(new Category("Fiction"));
        p.setBrand(new Brand("Penguin"));
        return p;
    }

    @Test
    @DisplayName("checkout creates PENDING_PAYMENT order, applies points discount, clears cart, and decrements stock")
    void checkout_withPointsRedemption_success() {
        Long userId = 1L;
        Long addressId = 100L;
        User user = mockUser(userId, 500); // 500 points = $5.00 discount

        Address address = new Address();
        try {
            var f = Address.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(address, addressId);
        } catch (Exception ignored) {}
        address.setUser(user);
        address.setFullName("Alex");
        address.setLine1("123 Street");
        address.setCity("Metropolis");
        address.setState("NY");
        address.setPostalCode("10001");
        address.setCountry("USA");

        Product book = mockProduct(20L, "Sample Novel", new BigDecimal("25.00"), 10);

        CartItem cartItem = new CartItem();
        cartItem.setUser(user);
        cartItem.setProduct(book);
        cartItem.setQuantity(2); // subtotal = $50.00

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(address));
        when(cartItemRepository.findByUserIdOrderById(userId)).thenReturn(List.of(cartItem));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        CheckoutRequest req = new CheckoutRequest(addressId, 200); // redeem 200 points = $2.00 discount

        OrderDto orderDto = orderService.checkout(userId, req);

        assertNotNull(orderDto);
        assertEquals(OrderStatus.PENDING_PAYMENT, orderDto.status());
        assertEquals(new BigDecimal("50.00"), orderDto.subtotal());
        assertEquals(200, orderDto.pointsRedeemed());
        assertEquals(new BigDecimal("2.00"), orderDto.discount());
        assertEquals(new BigDecimal("48.00"), orderDto.total());
        assertEquals(8, book.getStock()); // 10 - 2

        verify(cartItemRepository).deleteByUserId(userId);
        verify(productRepository).save(book);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    @DisplayName("pay processes credit card, sets status to PAID, and awards gift points")
    void pay_creditCard_success() {
        Long userId = 1L;
        Long orderId = 50L;
        User user = mockUser(userId, 300);

        Order order = new Order();
        try {
            var f = Order.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(order, orderId);
        } catch (Exception ignored) {}
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(new BigDecimal("100.00"));
        order.setPointsRedeemed(100); // 100 points redeemed ($1 discount)
        order.setDiscount(new BigDecimal("1.00"));
        order.setTotal(new BigDecimal("99.00"));
        order.setCreatedAt(LocalDateTime.now());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserId(orderId, userId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentRequest payReq = new PaymentRequest(
                PaymentMethod.CREDIT_CARD,
                "4111111111111111",
                "Alex Johnson",
                "12/28",
                "123"
        );

        OrderDto paidOrder = orderService.pay(userId, orderId, payReq);

        assertNotNull(paidOrder);
        assertEquals(OrderStatus.PAID, paidOrder.status());
        assertEquals(PaymentMethod.CREDIT_CARD, paidOrder.paymentMethod());
        assertNotNull(paidOrder.paidAt());
        // User had 300 points: -100 redeemed + 9 earned (99 * 0.1 = 9) = 209 points
        assertEquals(209, user.getGiftPoints());
        assertEquals(9, paidOrder.pointsEarned());
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("cancelOrder within 48h restores product stock and refunds gift points")
    void cancelOrder_within48h_restoresStockAndPoints() {
        Long userId = 1L;
        Long orderId = 77L;
        User user = mockUser(userId, 209);

        Product book = mockProduct(10L, "Dune", new BigDecimal("20.00"), 5);

        Order order = new Order();
        try {
            var f = Order.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(order, orderId);
        } catch (Exception ignored) {}
        order.setUser(user);
        order.setStatus(OrderStatus.PAID);
        order.setSubtotal(new BigDecimal("40.00"));
        order.setPointsRedeemed(100);
        order.setDiscount(new BigDecimal("1.00"));
        order.setTotal(new BigDecimal("39.00"));
        order.setPointsEarned(3);
        order.setCreatedAt(LocalDateTime.now().minusHours(2));
        order.setPaidAt(LocalDateTime.now().minusHours(2));

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(book);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("20.00"));
        order.getItems().add(item);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserId(orderId, userId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderDto cancelled = orderService.cancelOrder(userId, orderId);

        assertNotNull(cancelled);
        assertEquals(OrderStatus.CANCELLED, cancelled.status());
        assertEquals(7, book.getStock()); // 5 + 2 restored
        // Points: 209 + 100 refund - 3 earned deducted = 306 points
        assertEquals(306, user.getGiftPoints());
        verify(productRepository).save(book);
        verify(userRepository).save(user);
    }
}
