package com.example.demo.dto;

import com.example.demo.entity.Enums.Role;
import com.example.demo.entity.Enums.SellerStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

public final class AuthDtos {

    private AuthDtos() {
    }

    private static boolean withinBcryptLimit(String value) {
        return value == null || value.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public record AuthRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password) {

        @AssertTrue(message = "password must not exceed 72 UTF-8 bytes")
        public boolean isPasswordWithinBcryptLimit() {
            return withinBcryptLimit(password);
        }
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 80) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {

        @AssertTrue(message = "password must not exceed 72 UTF-8 bytes")
        public boolean isPasswordWithinBcryptLimit() {
            return withinBcryptLimit(password);
        }
    }

    public record SellerRegisterRequest(
            @NotBlank @Size(min = 2, max = 80) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(min = 2, max = 120) String businessName,
            @Size(max = 150) String legalBusinessName,
            @Size(max = 50) String taxIdentifier) {

        @AssertTrue(message = "password must not exceed 72 UTF-8 bytes")
        public boolean isPasswordWithinBcryptLimit() {
            return withinBcryptLimit(password);
        }
    }

    public record AuthResponse(String token, String tokenType, UserResponse user) {
    }

    public record UserResponse(
            Long id, String fullName, String email, Role role, SellerStatus sellerStatus, boolean active) {
    }

    public record AccountStatusRequest(@NotNull Boolean active) {
    }

    public record DeliveryAddress(
            @NotBlank @Size(max = 100) String recipientName,
            @NotBlank @Size(max = 30) String phone,
            @NotBlank @Size(max = 200) String addressLine1,
            @Size(max = 200) String addressLine2,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Size(max = 80) String region,
            @NotBlank @Size(max = 20) String postalCode,
            @NotBlank @Size(max = 80) String country) {
    }

    public record ProfileUpdateRequest(
            @NotBlank @Size(min = 2, max = 80) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @Valid DeliveryAddress deliveryAddress,
            boolean clearDeliveryAddress) {

        @AssertTrue(message = "Cannot save and clear a delivery address together")
        public boolean isDeliveryUpdateValid() {
            return deliveryAddress == null || !clearDeliveryAddress;
        }
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72) String newPassword) {

        @AssertTrue(message = "newPassword must not exceed 72 UTF-8 bytes")
        public boolean isNewPasswordWithinBcryptLimit() {
            return withinBcryptLimit(newPassword);
        }
    }

    public record UserProfileResponse(
            Long id, String fullName, String email, Role role, SellerStatus sellerStatus, boolean active,
            DeliveryAddress deliveryAddress) {
    }
}
