package com.ebookstore.controller;

import com.ebookstore.dto.Dtos.BrandDto;
import com.ebookstore.service.CatalogueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/brands")
@Tag(name = "Brands", description = "Browse book brands/publishers")
public class BrandController {

    private final CatalogueService catalogueService;

    public BrandController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping
    @Operation(summary = "List all brands", description = "Retrieves all available book brands/publishers.")
    public ResponseEntity<List<BrandDto>> getBrands() {
        return ResponseEntity.ok(catalogueService.getBrands());
    }
}
