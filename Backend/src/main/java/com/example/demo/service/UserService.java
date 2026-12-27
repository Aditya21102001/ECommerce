package com.example.demo.service;

import com.example.demo.dto.AuthDtos.ChangePasswordRequest;
import com.example.demo.dto.AuthDtos.DeliveryAddress;
import com.example.demo.dto.AuthDtos.ProfileUpdateRequest;
import com.example.demo.dto.AuthDtos.UserProfileResponse;
import com.example.demo.dto.AuthDtos.UserResponse;
import com.example.demo.entity.AppUser;
import com.example.demo.entity.Enums.Role;
import com.example.demo.entity.Seller;
import com.example.demo.entity.Enums.SellerStatus;
import com.example.demo.exception.ApiException;
import com.example.demo.repo.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Transactional(readOnly = true)
    public AppUser requireByEmail(String email, String resourceName) {
        return userRepository.findByEmail(email).orElseThrow(() -> ApiException.notFound(resourceName));
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional(readOnly = true)
    public boolean existsByRole(Role role) {
        return userRepository.existsByRole(role);
    }

    @Transactional(readOnly = true)
    public long countUsers() {
        return userRepository.count();
    }

    @Transactional
    public AppUser save(AppUser user) {
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> getUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toUserResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long userId) {
        return toUserResponse(requireById(userId));
    }

    @Transactional
    public UserResponse setAccountActive(String adminEmail, Long userId, boolean active) {
        AppUser admin = requireByEmail(adminEmail, "Administrator");
        AppUser user = requireById(userId);
        if (!active && user.getId().equals(admin.getId())) {
            throw ApiException.badRequest("Administrators cannot deactivate their own account");
        }
        if (!active && user.isActive() && user.getRole() == Role.ADMIN
                && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw ApiException.conflict("The last active administrator cannot be deactivated");
        }
        if (user.isActive() != active) {
            user.setActive(active);
            user.incrementTokenVersion();
        }
        return toUserResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        return toProfileResponse(requireByEmail(email, "User"));
    }

    @Transactional
    public UserProfileResponse updateProfile(String currentEmail, ProfileUpdateRequest request) {
        AppUser user = requireByEmail(currentEmail, "User");
        String updatedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (!user.getEmail().equals(updatedEmail)
                && userRepository.existsByEmailAndIdNot(updatedEmail, user.getId())) {
            throw ApiException.emailExists();
        }
        if (request.deliveryAddress() != null || request.clearDeliveryAddress()) {
            if (user.getRole() != Role.CUSTOMER) {
                throw new AccessDeniedException("Only customers can save delivery details");
            }
            updateDeliveryAddress(user, request.deliveryAddress());
        }
        user.setFullName(request.fullName().trim());
        user.setEmail(updatedEmail);
        return toProfileResponse(userRepository.save(user));
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        AppUser user = requireByEmail(email, "User");
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw ApiException.badRequest("New password must be different from the current password");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
    }

    private AppUser requireById(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
    }

    private void updateDeliveryAddress(AppUser user, DeliveryAddress address) {
        user.setRecipientName(address == null ? null : address.recipientName().trim());
        user.setPhone(address == null ? null : address.phone().trim());
        user.setAddressLine1(address == null ? null : address.addressLine1().trim());
        String line2 = address == null ? null : address.addressLine2();
        user.setAddressLine2(line2 == null || line2.isBlank() ? null : line2.trim());
        user.setCity(address == null ? null : address.city().trim());
        user.setRegion(address == null ? null : address.region().trim());
        user.setPostalCode(address == null ? null : address.postalCode().trim());
        user.setCountry(address == null ? null : address.country().trim());
    }

    private UserResponse toUserResponse(AppUser user) {
        Seller seller = user.getSellerProfile();
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                seller == null ? null : seller.getStatus(),
                user.isActive());
    }

    private UserProfileResponse toProfileResponse(AppUser user) {
        Seller seller = user.getSellerProfile();
        SellerStatus sellerStatus = seller == null ? null : seller.getStatus();
        DeliveryAddress address = user.hasDeliveryAddress()
                ? new DeliveryAddress(
                        user.getRecipientName(), user.getPhone(), user.getAddressLine1(), user.getAddressLine2(),
                        user.getCity(), user.getRegion(), user.getPostalCode(), user.getCountry())
                : null;
        return new UserProfileResponse(
                user.getId(), user.getFullName(), user.getEmail(),
                user.getRole(), sellerStatus, user.isActive(), address);
    }
}
