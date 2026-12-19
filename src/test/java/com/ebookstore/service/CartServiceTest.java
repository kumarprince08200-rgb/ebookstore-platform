package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.exception.ApiException;
import com.ebookstore.model.*;
import com.ebookstore.repository.Repositories.*;
import java.math.BigDecimal;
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
class CartServiceTest {

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    private CartService cartService;

    @BeforeEach
    void setUp() {
        cartService = new CartService(cartItemRepository, productRepository, userRepository);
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
        p.setDescription("Desc");
        p.setPrice(price);
        p.setStock(stock);
        p.setDeliveryDays(3);
        p.setCategory(new Category("Tech"));
        p.setBrand(new Brand("O'Reilly"));
        return p;
    }

    @Test
    @DisplayName("addToCart increases quantity and returns updated cart")
    void addToCart_success() {
        Long userId = 1L;
        Long productId = 10L;
        Product product = mockProduct(productId, "Clean Code", new BigDecimal("35.00"), 10);
        User user = new User();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(cartItemRepository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.empty());

        CartItem createdItem = new CartItem();
        createdItem.setUser(user);
        createdItem.setProduct(product);
        createdItem.setQuantity(2);

        when(cartItemRepository.findByUserIdOrderById(userId)).thenReturn(List.of(createdItem));

        CartDto result = cartService.addToCart(userId, new CartItemRequest(productId, 2));

        assertNotNull(result);
        assertEquals(1, result.items().size());
        assertEquals(2, result.totalQuantity());
        assertEquals(new BigDecimal("70.00"), result.subtotal());
        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    @DisplayName("addToCart throws bad request if stock is insufficient")
    void addToCart_insufficientStock() {
        Long userId = 1L;
        Long productId = 10L;
        Product product = mockProduct(productId, "Clean Code", new BigDecimal("35.00"), 2);
        User user = new User();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(cartItemRepository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () ->
                cartService.addToCart(userId, new CartItemRequest(productId, 5)));
        assertEquals(400, ex.getStatus().value());
        assertTrue(ex.getMessage().contains("Available stock"));
    }

    @Test
    @DisplayName("removeFromCart deletes item from repository")
    void removeFromCart_deletesItem() {
        Long userId = 1L;
        Long productId = 10L;
        CartItem item = new CartItem();

        when(cartItemRepository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.of(item));
        when(cartItemRepository.findByUserIdOrderById(userId)).thenReturn(List.of());

        CartDto result = cartService.removeFromCart(userId, productId);

        assertNotNull(result);
        assertEquals(0, result.items().size());
        verify(cartItemRepository).delete(item);
    }
}
