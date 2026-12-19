package com.ebookstore.service;

import com.ebookstore.dto.Dtos.*;
import com.ebookstore.exception.ApiException;
import com.ebookstore.model.User;
import com.ebookstore.repository.Repositories.UserRepository;
import com.ebookstore.security.TokenService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, tokenService);
    }

    @Test
    @DisplayName("register creates user, awards bonus points, and returns token")
    void register_success() {
        RegisterRequest req = new RegisterRequest("Jane Doe", "jane@example.com", "secret123");

        when(userRepository.findByEmailIgnoreCase("jane@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hashedSecret");

        User savedUser = new User();
        savedUser.setName("Jane Doe");
        savedUser.setEmail("jane@example.com");
        savedUser.setPasswordHash("hashedSecret");
        savedUser.setGiftPoints(100);

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            try {
                var field = User.class.getDeclaredField("id");
                field.setAccessible(true);
                field.set(u, 1L);
            } catch (Exception ignored) {}
            return u;
        });

        when(tokenService.issue(1L)).thenReturn("mock.token.jwt");

        AuthResponse res = authService.register(req);

        assertNotNull(res);
        assertEquals("mock.token.jwt", res.token());
        assertEquals("Jane Doe", res.user().name());
        assertEquals("jane@example.com", res.user().email());
        assertEquals(100, res.user().giftPoints());
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("register throws conflict if email is already taken")
    void register_duplicateEmail_throwsConflict() {
        RegisterRequest req = new RegisterRequest("Jane Doe", "existing@example.com", "secret123");
        when(userRepository.findByEmailIgnoreCase("existing@example.com")).thenReturn(Optional.of(new User()));

        ApiException ex = assertThrows(ApiException.class, () -> authService.register(req));
        assertEquals(409, ex.getStatus().value());
        assertTrue(ex.getMessage().contains("already in use"));
    }

    @Test
    @DisplayName("login with valid credentials returns token and user info")
    void login_validCredentials_success() {
        LoginRequest req = new LoginRequest("user@example.com", "password123");

        User user = new User();
        try {
            var field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, 5L);
        } catch (Exception ignored) {}
        user.setName("John User");
        user.setEmail("user@example.com");
        user.setPasswordHash("encodedHash");
        user.setGiftPoints(250);

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encodedHash")).thenReturn(true);
        when(tokenService.issue(5L)).thenReturn("login.token.123");

        AuthResponse res = authService.login(req);

        assertNotNull(res);
        assertEquals("login.token.123", res.token());
        assertEquals(5L, res.user().id());
        assertEquals(250, res.user().giftPoints());
    }

    @Test
    @DisplayName("login with wrong password throws unauthorized")
    void login_wrongPassword_throwsUnauthorized() {
        LoginRequest req = new LoginRequest("user@example.com", "wrongPass");

        User user = new User();
        user.setPasswordHash("encodedHash");

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass", "encodedHash")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> authService.login(req));
        assertEquals(401, ex.getStatus().value());
    }
}
