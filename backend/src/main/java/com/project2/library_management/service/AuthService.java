package com.project2.library_management.service;

import com.project2.library_management.dto.request.LoginRequest;
import com.project2.library_management.dto.request.RefreshTokenRequest;
import com.project2.library_management.dto.request.RegisterRequest;
import com.project2.library_management.dto.response.AuthResponse;
import com.project2.library_management.entity.RefreshToken;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = request.getUsername().trim();
        String normalizedEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : null;

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new IllegalArgumentException("Username đã tồn tại");
        }

        if (normalizedEmail != null && userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email đã tồn tại");
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        // Self-registration is always restricted to standard USER role.
        user.setRole(UserRole.USER);

        User savedUser = userRepository.save(user);
        return issueAuthTokens("Đăng ký thành công", savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));

        return issueAuthTokens("Đăng nhập thành công", user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken nextRefreshToken = refreshTokenService.rotateRefreshToken(request.getRefreshToken());
        User user = nextRefreshToken.getUser();
        String accessToken = jwtService.generateToken(toUserDetails(user));

        return new AuthResponse(
                "Làm mới phiên đăng nhập thành công",
                accessToken,
                nextRefreshToken.getToken(),
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole()
        );
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokenService.revokeToken(request.getRefreshToken());
    }

    private AuthResponse issueAuthTokens(String message, User user) {
        String accessToken = jwtService.generateToken(toUserDetails(user));
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        return new AuthResponse(
                message,
                accessToken,
                refreshToken.getToken(),
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole()
        );
    }

    private UserDetails toUserDetails(User user) {
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }
}
