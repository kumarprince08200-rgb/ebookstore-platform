package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.exception.ApiException;
import com.ebookstore.model.CartItem;
import com.ebookstore.model.Product;
import com.ebookstore.model.User;
import com.ebookstore.repository.Repositories.CartItemRepository;
import com.ebookstore.repository.Repositories.ProductRepository;
import com.ebookstore.repository.Repositories.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(CartItemRepository cartItemRepository,
                       ProductRepository productRepository,
                       UserRepository userRepository) {
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CartDto getCart(Long userId) {
        List<CartItem> items = cartItemRepository.findByUserIdOrderById(userId);
        return buildCartDto(items);
    }

    public CartDto addToCart(Long userId, CartItemRequest req) {
        if (req.quantity() <= 0) {
            return removeFromCart(userId, req.productId());
        }

        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> ApiException.notFound("Product"));

        if (product.getStock() <= 0) {
            throw ApiException.badRequest("Product is out of stock");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User"));

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, req.productId())
                .orElseGet(() -> {
                    CartItem ci = new CartItem();
                    ci.setUser(user);
                    ci.setProduct(product);
                    ci.setQuantity(0);
                    return ci;
                });

        int newQty = item.getQuantity() + req.quantity();
        if (newQty > product.getStock()) {
            throw ApiException.badRequest("Cannot add " + req.quantity() + " items. Available stock: " + product.getStock());
        }

        item.setQuantity(newQty);
        cartItemRepository.save(item);

        return getCart(userId);
    }

    public CartDto updateCartItem(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            return removeFromCart(userId, productId);
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product"));

        if (quantity > product.getStock()) {
            throw ApiException.badRequest("Requested quantity " + quantity + " exceeds available stock: " + product.getStock());
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> ApiException.notFound("Cart item"));

        item.setQuantity(quantity);
        cartItemRepository.save(item);

        return getCart(userId);
    }

    public CartDto removeFromCart(Long userId, Long productId) {
        cartItemRepository.findByUserIdAndProductId(userId, productId)
                .ifPresent(cartItemRepository::delete);
        return getCart(userId);
    }

    public void clearCart(Long userId) {
        cartItemRepository.deleteByUserId(userId);
    }

    private CartDto buildCartDto(List<CartItem> items) {
        List<CartItemDto> itemDtos = items.stream().map(ci -> {
            ProductDto pDto = CatalogueService.toProductDto(ci.getProduct());
            BigDecimal lineTotal = ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()));
            return new CartItemDto(pDto, ci.getQuantity(), lineTotal);
        }).toList();

        BigDecimal subtotal = itemDtos.stream()
                .map(CartItemDto::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalQuantity = itemDtos.stream()
                .mapToInt(CartItemDto::quantity)
                .sum();

        return new CartDto(itemDtos, subtotal, totalQuantity);
    }
}
