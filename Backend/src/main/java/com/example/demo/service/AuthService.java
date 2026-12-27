package com.example.demo.service;

import com.example.demo.exception.ApiException;
import com.example.demo.dto.AuthDtos.AuthResponse;
import com.example.demo.dto.AuthDtos.AuthRequest;
import com.example.demo.dto.AuthDtos.RegisterRequest;
import com.example.demo.dto.AuthDtos.SellerRegisterRequest;
import com.example.demo.dto.AuthDtos.UserResponse;
import com.example.demo.entity.AppUser;
import com.example.demo.entity.Enums.Role;
import com.example.demo.security.CustomUserDetailsService;
import com.example.demo.security.JwtService;
import com.example.demo.entity.Seller;
import com.example.demo.entity.Enums.SellerStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserService userService;
    private final SellerManagementService sellerManagementService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthService(
            UserService userService,
            SellerManagementService sellerManagementService,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            CustomUserDetailsService userDetailsService,
            JwtService jwtService) {
        this.userService = userService;
        this.sellerManagementService = sellerManagementService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email);
        AppUser savedUser = userService.save(createUser(
                request.fullName(), email, request.password(), Role.CUSTOMER));
        UserDetails userDetails = userDetailsService.loadUserByUsername(savedUser.getEmail());
        return createAuthResponse(savedUser, userDetails);
    }

    @Transactional
    public AuthResponse registerSeller(SellerRegisterRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email);

        AppUser user = userService.save(
                createUser(request.fullName(), email, request.password(), Role.SELLER));
        Seller seller = sellerManagementService.createPendingSeller(
                user,
                request.businessName().trim(),
                trimToNull(request.legalBusinessName()),
                trimToNull(request.taxIdentifier()));

        user.setSellerProfile(seller);
        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        return createAuthResponse(user, userDetails);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {
        String email = normalizeEmail(request.email());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        AppUser appUser = userService.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
        return createAuthResponse(appUser, (UserDetails) authentication.getPrincipal());
    }

    @Transactional(readOnly = true)
    public UserResponse getUserProfile(String email) {
        AppUser appUser = userService.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
        return toUserResponse(appUser);
    }

    private AuthResponse createAuthResponse(AppUser appUser, UserDetails userDetails) {
        return new AuthResponse(
                jwtService.generateToken(userDetails, appUser.getTokenVersion()),
                "Bearer",
                toUserResponse(appUser));
    }

    private UserResponse toUserResponse(AppUser appUser) {
        Seller seller = appUser.getSellerProfile();
        SellerStatus sellerStatus = seller == null ? null : seller.getStatus();
        return new UserResponse(
                appUser.getId(),
                appUser.getFullName(),
                appUser.getEmail(),
                appUser.getRole(),
                sellerStatus,
                appUser.isActive());
    }

    private AppUser createUser(String fullName, String email, String rawPassword, Role role) {
        return new AppUser(
                fullName.trim(),
                email,
                passwordEncoder.encode(rawPassword),
                role);
    }

    private void ensureEmailAvailable(String email) {
        if (userService.existsByEmail(email)) {
            throw ApiException.emailExists();
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
