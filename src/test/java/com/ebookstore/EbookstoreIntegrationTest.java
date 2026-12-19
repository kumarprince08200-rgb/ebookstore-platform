package com.ebookstore;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.model.OrderStatus;
import com.ebookstore.model.PaymentMethod;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EbookstoreIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Complete E-Commerce Flow: Auth -> Catalogue -> Cart -> Address -> Checkout -> Pay -> Buy Again -> Cancel")
    void fullEcommerceFlow() throws Exception {
        // 1. Register a new user
        RegisterRequest registerReq = new RegisterRequest("Test Buyer", "buyer@test.com", "password123");
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.user.giftPoints").value(100))
                .andReturn();

        AuthResponse auth = objectMapper.readValue(regRes.getResponse().getContentAsString(), AuthResponse.class);
        String token = "Bearer " + auth.token();

        // 2. Browse Categories and Products
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        MvcResult productsRes = mockMvc.perform(get("/api/products?size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andReturn();

        JsonNode productsJson = objectMapper.readTree(productsRes.getResponse().getContentAsString());
        Long productId = productsJson.get("content").get(0).get("id").asLong();

        // 3. View Product Details with estimated delivery
        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedDelivery").isString())
                .andExpect(jsonPath("$.inStock").value(true));

        // 4. Add product to Shopping Cart
        mockMvc.perform(post("/api/cart")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CartItemRequest(productId, 1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(1))
                .andExpect(jsonPath("$.items[0].product.id").value(productId));

        // 5. Add Delivery Address
        AddressRequest addressReq = new AddressRequest(
                "Test Buyer", "456 Market St", "Floor 12",
                "San Francisco", "CA", "94105", "USA"
        );
        MvcResult addrRes = mockMvc.perform(post("/api/addresses")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addressReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();

        AddressDto address = objectMapper.readValue(addrRes.getResponse().getContentAsString(), AddressDto.class);

        // 6. Checkout with gift points redemption (redeem 50 points = $0.50)
        CheckoutRequest checkoutReq = new CheckoutRequest(address.id(), 50);
        MvcResult orderRes = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(OrderStatus.PENDING_PAYMENT.name()))
                .andExpect(jsonPath("$.pointsRedeemed").value(50))
                .andExpect(jsonPath("$.discount").value(0.50))
                .andReturn();

        OrderDto createdOrder = objectMapper.readValue(orderRes.getResponse().getContentAsString(), OrderDto.class);

        // 7. Make Payment
        PaymentRequest payReq = new PaymentRequest(
                PaymentMethod.CREDIT_CARD,
                "4111222233334444",
                "Test Buyer",
                "11/27",
                "789"
        );
        MvcResult payRes = mockMvc.perform(post("/api/orders/" + createdOrder.id() + "/pay")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(OrderStatus.PAID.name()))
                .andExpect(jsonPath("$.cancellable").value(true))
                .andReturn();

        OrderDto paidOrder = objectMapper.readValue(payRes.getResponse().getContentAsString(), OrderDto.class);
        assertTrue(paidOrder.cancellable());

        // 8. Order History
        mockMvc.perform(get("/api/orders")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(paidOrder.id()));

        // 9. Buy In Again
        mockMvc.perform(post("/api/orders/" + paidOrder.id() + "/buy-again")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").isNumber());

        // 10. Cancel Order within 48 hrs
        mockMvc.perform(post("/api/orders/" + paidOrder.id() + "/cancel")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(OrderStatus.CANCELLED.name()));
    }
}
