package com.ebookstore.controller;

import com.ebookstore.dto.Dtos.ProductDto;
import com.ebookstore.security.AuthInterceptor;
import com.ebookstore.service.CatalogueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Browse, search, and view book details and recommendations")
public class ProductController {

    private final CatalogueService catalogueService;

    public ProductController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping
    @Operation(summary = "Search and filter products", description = "Filter books by category, brand, search keyword, and stock status with pagination.")
    public ResponseEntity<Page<ProductDto>> getProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id,asc") String sort) {

        String[] sortParts = sort.split(",");
        String sortProp = sortParts[0];
        Sort.Direction direction = sortParts.length > 1 && "desc".equalsIgnoreCase(sortParts[1])
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size), Sort.by(direction, sortProp));
        return ResponseEntity.ok(catalogueService.getProducts(categoryId, brandId, search, inStockOnly, pageable));
    }

    @GetMapping("/recommendations")
    @Operation(summary = "Get recommended products", description = "Personalized recommendations based on past purchase history, or popular books for new users.")
    public ResponseEntity<List<ProductDto>> getRecommendations(
            @RequestAttribute(value = AuthInterceptor.USER_ID_ATTR, required = false) Long userId,
            @RequestParam(defaultValue = "6") int limit) {
        return ResponseEntity.ok(catalogueService.getRecommendations(userId, limit));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product details", description = "Returns details of a book including tentative estimated delivery date.")
    public ResponseEntity<ProductDto> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(catalogueService.getProductById(id));
    }

    @GetMapping("/{id}/related")
    @Operation(summary = "Get related products", description = "Returns books in the same category as the selected book.")
    public ResponseEntity<List<ProductDto>> getRelatedProducts(
            @PathVariable Long id,
            @RequestParam(defaultValue = "4") int limit) {
        return ResponseEntity.ok(catalogueService.getRelatedProducts(id, limit));
    }
}
