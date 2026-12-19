package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.exception.ApiException;
import com.ebookstore.model.Address;
import com.ebookstore.model.User;
import com.ebookstore.repository.Repositories.AddressRepository;
import com.ebookstore.repository.Repositories.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressDto> getAddresses(Long userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(AddressService::toAddressDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressDto getAddress(Long userId, Long addressId) {
        Address address = addressRepository.findById(addressId)
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Address"));
        return toAddressDto(address);
    }

    public AddressDto createAddress(Long userId, AddressRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User"));

        Address address = new Address();
        address.setUser(user);
        address.setFullName(req.fullName().trim());
        address.setLine1(req.line1().trim());
        address.setLine2(req.line2() != null ? req.line2().trim() : null);
        address.setCity(req.city().trim());
        address.setState(req.state().trim());
        address.setPostalCode(req.postalCode().trim());
        address.setCountry(req.country().trim());

        Address saved = addressRepository.save(address);
        return toAddressDto(saved);
    }

    public void deleteAddress(Long userId, Long addressId) {
        Address address = addressRepository.findById(addressId)
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Address"));
        addressRepository.delete(address);
    }

    public static AddressDto toAddressDto(Address address) {
        if (address == null) return null;
        return new AddressDto(
                address.getId(),
                address.getFullName(),
                address.getLine1(),
                address.getLine2(),
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getCountry()
        );
    }
}
