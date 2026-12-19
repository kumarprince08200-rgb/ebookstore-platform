package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.exception.ApiException;
import com.ebookstore.model.Brand;
import com.ebookstore.model.Category;
import com.ebookstore.model.Product;
import com.ebookstore.repository.Repositories.BrandRepository;
import com.ebookstore.repository.Repositories.CategoryRepository;
import com.ebookstore.repository.Repositories.OrderItemRepository;
import com.ebookstore.repository.Repositories.ProductRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final OrderItemRepository orderItemRepository;

    public CatalogueService(ProductRepository productRepository,
                            CategoryRepository categoryRepository,
                            BrandRepository brandRepository,
                            OrderItemRepository orderItemRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public List<CategoryDto> getCategories() {
        return categoryRepository.findAll(Sort.by("name")).stream()
                .map(CatalogueService::toCategoryDto)
                .toList();
    }

    public List<BrandDto> getBrands() {
        return brandRepository.findAll(Sort.by("name")).stream()
                .map(CatalogueService::toBrandDto)
                .toList();
    }

    public Page<ProductDto> getProducts(Long categoryId, Long brandId, String search, Boolean inStockOnly, Pageable pageable) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            if (brandId != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), brandId));
            }

            if (inStockOnly != null && inStockOnly) {
                predicates.add(cb.greaterThan(root.get("stock"), 0));
            }

            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate titleMatch = cb.like(cb.lower(root.get("title")), pattern);
                Predicate authorMatch = cb.like(cb.lower(root.get("author")), pattern);
                Predicate descMatch = cb.like(cb.lower(root.get("description")), pattern);
                predicates.add(cb.or(titleMatch, authorMatch, descMatch));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return productRepository.findAll(spec, pageable).map(CatalogueService::toProductDto);
    }

    public ProductDto getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product"));
        return toProductDto(product);
    }

    public List<ProductDto> getRelatedProducts(Long productId, int limit) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product"));

        Pageable pageable = PageRequest.of(0, Math.max(1, limit));
        return productRepository.findRelated(product.getCategory().getId(), productId, pageable).stream()
                .map(CatalogueService::toProductDto)
                .toList();
    }

    public List<ProductDto> getRecommendations(Long userId, int limit) {
        int targetLimit = Math.max(1, limit);
        Set<Long> excludeIds = new HashSet<>();

        if (userId != null) {
            List<Long> purchasedProductIds = orderItemRepository.findPurchasedProductIds(userId);
            excludeIds.addAll(purchasedProductIds);

            if (!purchasedProductIds.isEmpty()) {
                // Find categories of purchased products
                List<Product> purchasedProducts = productRepository.findAllById(purchasedProductIds);
                Set<Long> categoryIds = purchasedProducts.stream()
                        .map(p -> p.getCategory().getId())
                        .collect(Collectors.toSet());

                if (!categoryIds.isEmpty()) {
                    List<Product> recs = productRepository.findByCategoriesExcluding(
                            categoryIds,
                            excludeIds.isEmpty() ? List.of(-1L) : excludeIds,
                            PageRequest.of(0, targetLimit)
                    );

                    if (!recs.isEmpty()) {
                        List<ProductDto> result = recs.stream()
                                .map(CatalogueService::toProductDto)
                                .collect(Collectors.toList());

                        if (result.size() >= targetLimit) {
                            return result;
                        }
                    }
                }
            }
        }

        // Fallback / backfill: recommend top available in-stock products
        Pageable pageable = PageRequest.of(0, targetLimit, Sort.by("id").descending());
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThan(root.get("stock"), 0));
            if (!excludeIds.isEmpty()) {
                predicates.add(cb.not(root.get("id").in(excludeIds)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return productRepository.findAll(spec, pageable).stream()
                .map(CatalogueService::toProductDto)
                .toList();
    }

    public static CategoryDto toCategoryDto(Category category) {
        if (category == null) return null;
        return new CategoryDto(category.getId(), category.getName());
    }

    public static BrandDto toBrandDto(Brand brand) {
        if (brand == null) return null;
        return new BrandDto(brand.getId(), brand.getName());
    }

    public static ProductDto toProductDto(Product product) {
        if (product == null) return null;
        LocalDate estimatedDelivery = LocalDate.now().plusDays(Math.max(1, product.getDeliveryDays()));
        return new ProductDto(
                product.getId(),
                product.getTitle(),
                product.getAuthor(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getStock() > 0,
                toCategoryDto(product.getCategory()),
                toBrandDto(product.getBrand()),
                estimatedDelivery
        );
    }
}
