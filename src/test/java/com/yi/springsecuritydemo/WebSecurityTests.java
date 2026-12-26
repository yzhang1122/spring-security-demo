package com.yi.springsecuritydemo;

import com.yi.springsecuritydemo.config.LoggingOneTimeTokenHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.ott.OneTimeToken;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"demo.user-password=user-pw", "demo.admin-password=admin-pw"})
@AutoConfigureMockMvc
class WebSecurityTests {

    @Autowired
    private MockMvc mvc;

    @MockitoSpyBean
    private LoggingOneTimeTokenHandler oneTimeTokenHandler;

    private final MockHttpSession session = new MockHttpSession();

    @Test
    void homePageIsPublic() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You are not logged in")));
    }

    @Test
    void homePageShowsTheLoggedInUser() throws Exception {
        logInWithPassword("user", "user-pw");
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("ROLE_USER")))
                .andExpect(content().string(containsString("FACTOR_PASSWORD")));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/login").session(session).with(csrf()).param("username", "user").param("password", "wrong"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void adminPageRedirectsAnonymousUsersToLogin() throws Exception {
        expectAdminPageRedirectsTo("/login");
    }

    @Test
    void adminPageNeedsBothFactors() throws Exception {
        logInWithPassword("admin", "admin-pw");
        expectAdminPageRedirectsTo("factor.type=ott");

        logInWithOneTimeToken("admin");
        mvc.perform(get("/admin").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You passed both factors")));
    }

    @Test
    void oneTimeTokenAloneDoesNotOpenTheAdminPage() throws Exception {
        logInWithOneTimeToken("admin");
        expectAdminPageRedirectsTo("factor.type=password");
    }

    @Test
    void bothFactorsDoNotReplaceTheAdminRole() throws Exception {
        logInWithPassword("user", "user-pw");
        logInWithOneTimeToken("user");
        mvc.perform(get("/admin").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void formPostWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/login").param("username", "user").param("password", "user-pw"))
                .andExpect(status().isForbidden());
    }

    private void expectAdminPageRedirectsTo(String expected) throws Exception {
        mvc.perform(get("/admin").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString(expected)));
    }

    private void logInWithPassword(String username, String password) throws Exception {
        mvc.perform(post("/login").session(session).with(csrf())
                        .param("username", username).param("password", password))
                .andExpect(redirectedUrl("/"));
    }

    private void logInWithOneTimeToken(String username) throws Exception {
        mvc.perform(post("/ott/generate").session(session).with(csrf()).param("username", username))
                .andExpect(redirectedUrl("/login/ott"));
        ArgumentCaptor<OneTimeToken> token = ArgumentCaptor.forClass(OneTimeToken.class);
        verify(oneTimeTokenHandler).handle(any(), any(), token.capture());
        mvc.perform(post("/login/ott").session(session).with(csrf()).param("token", token.getValue().getTokenValue()))
                .andExpect(status().is3xxRedirection());
    }

}
