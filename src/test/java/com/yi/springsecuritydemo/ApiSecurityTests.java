package com.yi.springsecuritydemo;

import java.time.Instant;

import com.jayway.jsonpath.JsonPath;
import com.yi.springsecuritydemo.config.JwtConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"demo.user-password=user-pw", "demo.admin-password=admin-pw"})
@AutoConfigureMockMvc
class ApiSecurityTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void tokenRequiresValidCredentials() throws Exception {
        mvc.perform(post("/api/token")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/token").with(httpBasic("user", "wrong"))).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenCannotBeExchangedForANewToken() throws Exception {
        mvc.perform(withToken(post("/api/token"), userToken())).andExpect(status().isUnauthorized());
    }

    @Test
    void timeAcceptsOnlyAValidToken() throws Exception {
        mvc.perform(get("/api/time")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/time").with(httpBasic("user", "user-pw"))).andExpect(status().isUnauthorized());
        mvc.perform(withToken(get("/api/time"), "not-a-jwt")).andExpect(status().isUnauthorized());
        mvc.perform(withToken(get("/api/time"), userToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user").value("user"))
                .andExpect(jsonPath("$.time").isNotEmpty());
    }

    @Test
    void expiredTokenAndForeignIssuerAreRejected() throws Exception {
        Instant now = Instant.now();
        String expired = signedToken(JwtConfig.ISSUER, now.minusSeconds(600), now.minusSeconds(300));
        String foreign = signedToken("someone-else", now, now.plusSeconds(300));
        mvc.perform(withToken(get("/api/time"), expired)).andExpect(status().isUnauthorized());
        mvc.perform(withToken(get("/api/time"), foreign)).andExpect(status().isUnauthorized());
    }

    @Test
    void secretIsForAdmins() throws Exception {
        mvc.perform(withToken(get("/api/secret"), userToken())).andExpect(status().isForbidden());
        mvc.perform(withToken(get("/api/secret"), adminToken())).andExpect(status().isOk());
    }

    @Test
    void profileIsForItsOwnerAndAdmins() throws Exception {
        mvc.perform(withToken(get("/api/users/user"), userToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_USER"));
        mvc.perform(withToken(get("/api/users/admin"), userToken())).andExpect(status().isForbidden());
        mvc.perform(withToken(get("/api/users/user"), adminToken())).andExpect(status().isOk());
        mvc.perform(withToken(get("/api/users/nobody"), adminToken())).andExpect(status().isNotFound());
        // A regular user cannot find out which accounts exist.
        mvc.perform(withToken(get("/api/users/nobody"), userToken())).andExpect(status().isForbidden());
    }

    private String userToken() throws Exception {
        return requestToken("user", "user-pw");
    }

    private String adminToken() throws Exception {
        return requestToken("admin", "admin-pw");
    }

    private String requestToken(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/token").with(httpBasic(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.access_token");
    }

    private String signedToken(String issuer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer).subject("user").issuedAt(issuedAt).expiresAt(expiresAt).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

}
