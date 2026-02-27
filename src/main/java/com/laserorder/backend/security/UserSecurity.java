package com.laserorder.backend.security;

import com.laserorder.backend.entity.User;
import com.laserorder.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("userSecurity")
@RequiredArgsConstructor
public class UserSecurity {

    private final UserRepository userRepository;

    public boolean isOwner(Authentication authentication, Long userId) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        String currentUserEmail = authentication.getName();
        User user = userRepository.findById(userId).orElse(null);
        
        if (user == null) {
            return false;
        }

        return currentUserEmail.equals(user.getEmail());
    }
}
