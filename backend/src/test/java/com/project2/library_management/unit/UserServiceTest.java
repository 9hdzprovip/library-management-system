package com.project2.library_management.unit;

import com.project2.library_management.dto.request.UserUpdateRequest;
import com.project2.library_management.dto.response.UpdateResponse;
import com.project2.library_management.dto.response.UserResponse;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.service.AuditLogService;
import com.project2.library_management.service.RefreshTokenService;
import com.project2.library_management.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private AuditLogService auditLogService;

    private UserService userService;
    private User admin;
    private User librarian;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder, refreshTokenService, auditLogService);
        admin = new User(1L, "admin", "encoded-admin", "Quan Tri", "admin@hust.edu.vn", UserRole.ADMIN, LocalDateTime.now());
        librarian = new User(2L, "librarian", "encoded-lib", "Thu Thu", "lib@hust.edu.vn", UserRole.LIBRARIAN, LocalDateTime.now());
    }

    @Test
    void updateUser_allowsBlankPassword_andKeepsExistingPassword() {
        UserUpdateRequest req = new UserUpdateRequest("librarian", "", "Thu Thu Chinh", "lib@hust.edu.vn", UserRole.LIBRARIAN);

        when(userRepository.findById(2L)).thenReturn(Optional.of(librarian));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateResponse<UserResponse> res = userService.updateUser(2L, req, "admin");

        assertTrue(res.isUpdated());
        assertEquals("Thu Thu Chinh", res.getData().getFullName());
        assertEquals("encoded-lib", librarian.getPassword());
        verify(passwordEncoder, never()).encode(any());
        verify(refreshTokenService, never()).revokeAllForUser(2L);
        verify(auditLogService).record(eq("admin"), eq("USER_UPDATE"), eq("USER"), eq(2L), anyString());
    }

    @Test
    void updateUser_revokesSessionsAndAudits_whenRoleChanges() {
        UserUpdateRequest req = new UserUpdateRequest(null, null, null, null, UserRole.USER);

        when(userRepository.findById(2L)).thenReturn(Optional.of(librarian));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateResponse<UserResponse> res = userService.updateUser(2L, req, "admin");

        assertEquals(UserRole.USER, res.getData().getRole());
        verify(refreshTokenService).revokeAllForUser(2L);
        verify(auditLogService).record(eq("admin"), eq("USER_ROLE_CHANGE"), eq("USER"), eq(2L), anyString());
    }

    @Test
    void updateUser_blocksDemotingLastAdmin() {
        UserUpdateRequest req = new UserUpdateRequest(null, null, null, null, UserRole.LIBRARIAN);

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.countByRole(UserRole.ADMIN)).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> userService.updateUser(1L, req, "admin"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteUser_blocksSelfDeleteAndLastAdminDelete() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(BusinessRuleException.class, () -> userService.deleteUser(1L, "admin"));

        when(userRepository.countByRole(UserRole.ADMIN)).thenReturn(1L);
        assertThrows(BusinessRuleException.class, () -> userService.deleteUser(1L, "other-admin"));
        verify(userRepository, never()).delete(any());
    }
}
