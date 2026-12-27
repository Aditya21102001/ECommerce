package com.example.demo.security;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Enums.Role;
import com.example.demo.service.UserService;
import com.example.demo.entity.Seller;
import com.example.demo.entity.Enums.SellerStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserService userService;

    public CustomUserDetailsService(UserService userService) {
        this.userService = userService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        AppUser appUser = userService.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        String authority = switch (appUser.getRole()) {
            case ADMIN -> "ROLE_ADMIN";
            case CUSTOMER -> "ROLE_CUSTOMER";
            case SELLER -> approvedSellerAuthority(appUser) ? "ROLE_SELLER" : "ROLE_SELLER_PENDING";
        };

        return new AppUserPrincipal(
                appUser.getEmail(),
                appUser.getPassword(),
                appUser.isActive(),
                appUser.getTokenVersion(),
                authority);
    }

    private boolean approvedSellerAuthority(AppUser appUser) {
        if (appUser.getRole() != Role.SELLER) {
            return false;
        }
        Seller seller = appUser.getSellerProfile();
        return seller != null && seller.getStatus() == SellerStatus.APPROVED;
    }
}
