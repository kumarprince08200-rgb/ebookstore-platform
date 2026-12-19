package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogueServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    private CatalogueService catalogueService;

    @BeforeEach
    void setUp() {
        catalogueService = new CatalogueService(
                productRepository,
                categoryRepository,
                brandRepository,
                orderItemRepository
        );
    }

    @Test
    @DisplayName("getProductById returns product with estimated delivery date")
    void getProductById_success() {
        Category cat = new Category("Science & Tech");
        Brand brand = new Brand("MIT Press");
        Product p = new Product();
        try {
            var f = Product.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(p, 1L);
        } catch (Exception ignored) {}
        p.setTitle("Deep Learning");
        p.setAuthor("Ian Goodfellow");
        p.setPrice(new BigDecimal("60.00"));
        p.setStock(10);
        p.setDeliveryDays(4);
        p.setCategory(cat);
        p.setBrand(brand);

        when(productRepository.findById(1L)).thenReturn(Optional.of(p));

        ProductDto dto = catalogueService.getProductById(1L);

        assertNotNull(dto);
        assertEquals("Deep Learning", dto.title());
        assertEquals("Science & Tech", dto.category().name());
        assertEquals("MIT Press", dto.brand().name());
        assertNotNull(dto.estimatedDelivery());
        assertTrue(dto.inStock());
    }

    @Test
    @DisplayName("getRecommendations recommends categories from purchased products")
    void getRecommendations_withHistory() {
        Long userId = 2L;
        when(orderItemRepository.findPurchasedProductIds(userId)).thenReturn(List.of(10L));

        Category cat = new Category("Business");
        try {
            var f = Category.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(cat, 5L);
        } catch (Exception ignored) {}

        Product purchased = new Product();
        purchased.setCategory(cat);

        Product recommended = new Product();
        try {
            var f = Product.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(recommended, 11L);
        } catch (Exception ignored) {}
        recommended.setTitle("The Lean Startup");
        recommended.setPrice(new BigDecimal("25.00"));
        recommended.setStock(15);
        recommended.setDeliveryDays(2);
        recommended.setCategory(cat);

        when(productRepository.findAllById(List.of(10L))).thenReturn(List.of(purchased));
        when(productRepository.findByCategoriesExcluding(eq(Set.of(5L)), eq(Set.of(10L)), any(PageRequest.class)))
                .thenReturn(List.of(recommended));

        List<ProductDto> recs = catalogueService.getRecommendations(userId, 6);

        assertNotNull(recs);
        assertEquals(1, recs.size());
        assertEquals("The Lean Startup", recs.get(0).title());
    }
}
