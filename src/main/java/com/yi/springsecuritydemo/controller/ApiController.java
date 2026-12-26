package com.yi.springsecuritydemo.controller;

import java.time.ZonedDateTime;

import com.yi.springsecuritydemo.service.UserProfileService;
import com.yi.springsecuritydemo.service.UserProfileService.UserProfile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final UserProfileService userProfileService;

    public ApiController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    /** Any valid token. */
    @GetMapping("/time")
    public TimeResponse currentTime(@AuthenticationPrincipal Jwt jwt) {
        return new TimeResponse(jwt.getSubject(), ZonedDateTime.now());
    }

    /** Admins only, enforced by URL in the filter chain. */
    @GetMapping("/secret")
    public SecretResponse secret() {
        return new SecretResponse("Only admins can read this");
    }

    /** The user themselves or an admin, enforced on the service method. */
    @GetMapping("/users/{username}")
    public UserProfile userProfile(@PathVariable String username) {
        return userProfileService.getProfile(username);
    }

    public record TimeResponse(String user, ZonedDateTime time) {
    }

    public record SecretResponse(String message) {
    }

}
