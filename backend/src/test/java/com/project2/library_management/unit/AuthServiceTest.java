package com.project2.library_management.unit;

import com.project2.library_management.dto.request.RefreshTokenRequest;
import com.project2.library_management.dto.request.RegisterRequest;
import com.project2.library_management.dto.response.AuthResponse;
import com.project2.library_management.entity.RefreshToken;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.repository.RefreshTokenRepository;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.security.JwtService;
import com.project2.library_management.service.AuthService;
import com.project2.library_management.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private JwtService jwtService;
    private RefreshTokenService refreshTokenService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("test-jwt-secret-key-at-least-64-characters-long-for-hmac-sha-2026", 900_000L);
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, 604_800_000L);
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager, jwtService, refreshTokenService);
    }

    @Test
    void register_enforcesDefaultUserRole_andIssuesAccessAndRefreshTokens() {
        RegisterRequest request = new RegisterRequest("newreader", "Secret123", "Nguyen Van A", "Reader@Example.com");
        when(userRepository.existsByUsername("newreader")).thenReturn(false);
        when(userRepository.existsByEmail("reader@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("$2a$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals(UserRole.USER, userCaptor.getValue().getRole());
        assertEquals("reader@example.com", userCaptor.getValue().getEmail());
        assertNotNull(response.getAccessToken());
        assertNotNull(response.getRefreshToken());
        assertEquals(UserRole.USER, response.getRole());
        assertEquals(42L, response.getUserId());
    }

    @Test
    void register_throwsWhenUsernameAlreadyExists() {
        RegisterRequest request = new RegisterRequest("admin", "Secret123", "Dup User", "dup@example.com");
        when(userRepository.existsByUsername("admin")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void refresh_rotatesTokenAndRevokesPrevious() {
        User user = new User(10L, "student1", "hash", "Student One", "s1@edu.vn", UserRole.USER, LocalDateTime.now());
        RefreshToken existing = new RefreshToken();
        existing.setId(1L);
        existing.setUser(user);
        existing.setToken("old-refresh-token");
        existing.setExpiresAt(LocalDateTime.now().plusDays(5));
        existing.setRevoked(false);

        when(refreshTokenRepository.findByToken("old-refresh-token")).thenReturn(Optional.of(existing));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.refresh(new RefreshTokenRequest("old-refresh-token"));

        assertTrue(existing.isRevoked());
        assertNotNull(response.getAccessToken());
        assertNotNull(response.getRefreshToken());
        assertNotEquals("old-refresh-token", response.getRefreshToken());
    }

    @Test
    void refresh_revokesAllUserTokens_whenReusingRevokedToken() {
        User user = new User(10L, "student1", "hash", "Student One", "s1@edu.vn", UserRole.USER, LocalDateTime.now());
        RefreshToken reused = new RefreshToken();
        reused.setUser(user);
        reused.setToken("stolen-token");
        reused.setExpiresAt(LocalDateTime.now().plusDays(5));
        reused.setRevoked(true);

        when(refreshTokenRepository.findByToken("stolen-token")).thenReturn(Optional.of(reused));

        assertThrows(IllegalArgumentException.class, () -> authService.refresh(new RefreshTokenRequest("stolen-token")));
        verify(refreshTokenRepository).revokeAllByUserId(10L);
    }
}
