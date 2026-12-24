package com.project2.library_management.service;

import com.project2.library_management.dto.request.UserRequest;
import com.project2.library_management.dto.request.UserUpdateRequest;
import com.project2.library_management.dto.response.ReaderSummaryResponse;
import com.project2.library_management.dto.response.UpdateResponse;
import com.project2.library_management.dto.response.UserResponse;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final AuditLogService auditLogService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService,
            AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.auditLogService = auditLogService;
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<ReaderSummaryResponse> getReaders(String keyword) {
        String safeKeyword = keyword != null ? keyword.trim() : null;
        return userRepository.findReadersByRoleAndKeyword(UserRole.USER, safeKeyword)
                .stream()
                .map(u -> new ReaderSummaryResponse(u.getId(), u.getUsername(), u.getFullName(), u.getEmail()))
                .toList();
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng với id = " + id));
        return convertToResponse(user);
    }

    public UserResponse getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng: " + username));
        return convertToResponse(user);
    }

    @Transactional
    public UserResponse createUser(UserRequest request, String actorUsername) {
        String normalizedUsername = request.getUsername().trim();
        String normalizedEmail = normalizeEmail(request.getEmail());

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new IllegalArgumentException("Tên đăng nhập đã tồn tại");
        }
        if (normalizedEmail != null && userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email đã tồn tại");
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setRole(request.getRole());

        User savedUser = userRepository.save(user);
        auditLogService.record(actorUsername, "USER_CREATE", "USER", savedUser.getId(),
                "Created user=" + savedUser.getUsername() + ", role=" + savedUser.getRole());
        return convertToResponse(savedUser);
    }

    @Transactional
    public UpdateResponse<UserResponse> updateUser(Long id, UserUpdateRequest request, String actorUsername) {
        User oldUser = userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng với id = " + id));
        boolean isChanged = false;
        boolean securityChanged = false;
        UserRole previousRole = oldUser.getRole();

        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            String nextUsername = request.getUsername().trim();
            if (!Objects.equals(oldUser.getUsername(), nextUsername)) {
                if (userRepository.existsByUsername(nextUsername)) {
                    throw new IllegalArgumentException("Tên đăng nhập đã tồn tại");
                }
                oldUser.setUsername(nextUsername);
                isChanged = true;
                securityChanged = true;
            }
        }

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            if (oldUser.getPassword() == null || !passwordEncoder.matches(request.getPassword(), oldUser.getPassword())) {
                oldUser.setPassword(passwordEncoder.encode(request.getPassword()));
                isChanged = true;
                securityChanged = true;
            }
        }

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            String nextFullName = request.getFullName().trim();
            if (!Objects.equals(oldUser.getFullName(), nextFullName)) {
                oldUser.setFullName(nextFullName);
                isChanged = true;
            }
        }

        if (request.getEmail() != null) {
            String nextEmail = normalizeEmail(request.getEmail());
            if (!Objects.equals(oldUser.getEmail(), nextEmail)) {
                if (nextEmail != null && userRepository.existsByEmail(nextEmail)) {
                    throw new IllegalArgumentException("Email đã tồn tại");
                }
                oldUser.setEmail(nextEmail);
                isChanged = true;
            }
        }

        boolean roleChanged = false;
        if (request.getRole() != null && !Objects.equals(previousRole, request.getRole())) {
            if (previousRole == UserRole.ADMIN && userRepository.countByRole(UserRole.ADMIN) <= 1) {
                throw new BusinessRuleException("Không thể hạ quyền quản trị viên (ADMIN) cuối cùng của hệ thống");
            }
            oldUser.setRole(request.getRole());
            isChanged = true;
            securityChanged = true;
            roleChanged = true;
        }

        User savedUser = isChanged ? userRepository.save(oldUser) : oldUser;
        if (securityChanged) {
            refreshTokenService.revokeAllForUser(savedUser.getId());
        }
        if (roleChanged) {
            auditLogService.record(actorUsername, "USER_ROLE_CHANGE", "USER", savedUser.getId(),
                    "Changed role for user=" + savedUser.getUsername() + ": " + previousRole + " -> " + savedUser.getRole());
        } else if (isChanged) {
            auditLogService.record(actorUsername, "USER_UPDATE", "USER", savedUser.getId(),
                    "Updated user=" + savedUser.getUsername() + (securityChanged ? " (credentials changed, sessions revoked)" : ""));
        }

        String message = isChanged ? "Cập nhật người dùng thành công" : "Không có gì thay đổi";
        return new UpdateResponse<>(message, isChanged, convertToResponse(savedUser));
    }

    @Transactional
    public void deleteUser(Long id, String actorUsername) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng với id = " + id));
        if (actorUsername != null && actorUsername.equals(user.getUsername())) {
            throw new BusinessRuleException("Bạn không thể tự xóa tài khoản đang đăng nhập của chính mình");
        }
        if (user.getRole() == UserRole.ADMIN && userRepository.countByRole(UserRole.ADMIN) <= 1) {
            throw new BusinessRuleException("Không thể xóa quản trị viên (ADMIN) cuối cùng của hệ thống");
        }
        refreshTokenService.revokeAllForUser(id);
        userRepository.delete(user);
        auditLogService.record(actorUsername, "USER_DELETE", "USER", id,
                "Deleted user=" + user.getUsername() + ", role=" + user.getRole());
    }

    private String normalizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        return email.trim().toLowerCase();
    }

    private UserResponse convertToResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
