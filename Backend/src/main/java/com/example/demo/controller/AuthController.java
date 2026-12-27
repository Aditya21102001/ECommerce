package com.example.demo.controller;

import com.example.demo.dto.AuthDtos.AuthRequest;
import com.example.demo.dto.AuthDtos.AuthResponse;
import com.example.demo.dto.AuthDtos.ChangePasswordRequest;
import com.example.demo.dto.AuthDtos.ProfileUpdateRequest;
import com.example.demo.dto.AuthDtos.RegisterRequest;
import com.example.demo.dto.AuthDtos.SellerRegisterRequest;
import com.example.demo.dto.AuthDtos.UserProfileResponse;
import com.example.demo.dto.AuthDtos.UserResponse;
import com.example.demo.service.AuthService;
import com.example.demo.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping({"/auth/register", "/auth/register/customer"})
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/auth/register/seller")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerSeller(@Valid @RequestBody SellerRegisterRequest request) {
        return authService.registerSeller(request);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        return authService.login(request);
    }

    @GetMapping("/auth/me")
    public UserResponse currentUser(@AuthenticationPrincipal UserDetails userDetails) {
        return authService.getUserProfile(userDetails.getUsername());
    }

    @GetMapping("/customer/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public UserResponse customerProfile(@AuthenticationPrincipal UserDetails userDetails) {
        return authService.getUserProfile(userDetails.getUsername());
    }

    @GetMapping("/seller/me")
    @PreAuthorize("hasRole('SELLER')")
    public UserResponse sellerProfile(@AuthenticationPrincipal UserDetails userDetails) {
        return authService.getUserProfile(userDetails.getUsername());
    }

    @GetMapping("/admin/me")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse adminProfile(@AuthenticationPrincipal UserDetails userDetails) {
        return authService.getUserProfile(userDetails.getUsername());
    }

    @GetMapping("/users/me")
    public UserProfileResponse getProfile(@AuthenticationPrincipal UserDetails userDetails) {
        return userService.getProfile(userDetails.getUsername());
    }

    @PutMapping("/users/me")
    public UserProfileResponse updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ProfileUpdateRequest request) {
        return userService.updateProfile(userDetails.getUsername(), request);
    }

    @PutMapping("/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userDetails.getUsername(), request);
    }
}
