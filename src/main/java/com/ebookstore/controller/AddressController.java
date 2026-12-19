package com.ebookstore.controller;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.security.AuthInterceptor;
import com.ebookstore.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/addresses")
@Tag(name = "Addresses", description = "Delivery address management")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    @Operation(summary = "List all user addresses", description = "Retrieves all saved delivery addresses for the authenticated user.")
    public ResponseEntity<List<AddressDto>> getAddresses(@RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId) {
        return ResponseEntity.ok(addressService.getAddresses(userId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get delivery address details", description = "Retrieves a single delivery address by ID.")
    public ResponseEntity<AddressDto> getAddress(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long id) {
        return ResponseEntity.ok(addressService.getAddress(userId, id));
    }

    @PostMapping
    @Operation(summary = "Add a new delivery address", description = "Saves a new shipping/delivery address for the user.")
    public ResponseEntity<AddressDto> createAddress(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @Valid @RequestBody AddressRequest req) {
        AddressDto created = addressService.createAddress(userId, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a delivery address", description = "Removes a delivery address by ID.")
    public ResponseEntity<Void> deleteAddress(
            @RequestAttribute(AuthInterceptor.USER_ID_ATTR) Long userId,
            @PathVariable Long id) {
        addressService.deleteAddress(userId, id);
        return ResponseEntity.noContent().build();
    }
}
