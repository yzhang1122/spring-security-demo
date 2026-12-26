package com.yi.springsecuritydemo.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProfileService {

    private final UserDetailsManager users;

    public UserProfileService(UserDetailsManager users) {
        this.users = users;
    }

    @PreAuthorize("hasRole('ADMIN') or #username == authentication.name")
    public UserProfile getProfile(String username) {
        // Checked first because UsernameNotFoundException would be reported as 401 instead of 404.
        if (!users.userExists(username)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        var user = users.loadUserByUsername(username);
        return new UserProfile(user.getUsername(),
                user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
    }

    public record UserProfile(String username, List<String> authorities) {
    }

}
