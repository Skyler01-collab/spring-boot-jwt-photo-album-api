package com.example.springDemoWithRest.Controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.example.springDemoWithRest.Model.Account;
import com.example.springDemoWithRest.Security.SecurityConfig;
import com.example.springDemoWithRest.Service.AccountService;
import com.example.springDemoWithRest.Service.TokenService;

/**
 * Web-layer slice test. Only AuthController + your real SecurityConfig are loaded;
 * every service is a Mockito fake, so no database is involved.
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private AccountService accountService;

    /** Pretends a valid JWT for this email with the given scope was sent (no real token needed). */
    private static RequestPostProcessor jwtFor(String email, String... scopes) {
        SimpleGrantedAuthority[] authorities = new SimpleGrantedAuthority[scopes.length];
        for (int i = 0; i < scopes.length; i++) {
            authorities[i] = new SimpleGrantedAuthority("SCOPE_" + scopes[i]);
        }
        return jwt().jwt(j -> j.subject(email)).authorities(authorities);
    }

    private static Account account(long id, String email, String authorities) {
        Account a = new Account();
        a.setId(id);
        a.setEmail(email);
        a.setAuthorities(authorities);
        return a;
    }

    // ---------- POST /auth/token ----------

    @Test
    void token_returns200AndToken_forValidCredentials() throws Exception {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(
                        "skyler@gmail.com", null, List.of(new SimpleGrantedAuthority("USER"))));
        when(tokenService.generateToken(any(Authentication.class))).thenReturn("fake-jwt");

        mockMvc.perform(post("/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"skyler@gmail.com\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenString").value("fake-jwt"));
    }

    @Test
    void token_returns400AndEmptyToken_forBadCredentials() throws Exception {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad credentials"));

        mockMvc.perform(post("/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"skyler@gmail.com\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.tokenString").value(""));
    }

    // ---------- POST /auth/users/add ----------

    @Test
    void addUser_returns201_forValidBody() throws Exception {
        mockMvc.perform(post("/auth/users/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().string("ACCOUNT_ADDED"));
    }

    @Test
    void addUser_returns400_forInvalidEmail() throws Exception {
        mockMvc.perform(post("/auth/users/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"secret123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addUser_returns400_whenPasswordTooShort() throws Exception {
        mockMvc.perform(post("/auth/users/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@example.com\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- GET /auth/users ----------

    @Test
    void users_returns401_withoutToken() throws Exception {
        mockMvc.perform(get("/auth/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void users_returns403_whenScopeIsNeitherUserNorAdmin() throws Exception {
        mockMvc.perform(get("/auth/users").with(jwtFor("x@example.com", "SOMETHING_ELSE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void users_returnsList_forUserScope() throws Exception {
        when(accountService.findAll()).thenReturn(List.of(
                account(1L, "skyler@gmail.com", "USER"),
                account(2L, "julian@gmail.com", "ADMIN USER")));

        mockMvc.perform(get("/auth/users").with(jwtFor("skyler@gmail.com", "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].email").value("skyler@gmail.com"))
                .andExpect(jsonPath("$[1].authorities").value("ADMIN USER"));
    }

    // ---------- GET /auth/profile ----------

    @Test
    void profile_returnsTheLoggedInUsersAccount() throws Exception {
        when(accountService.findByEmail("skyler@gmail.com"))
                .thenReturn(Optional.of(account(1L, "skyler@gmail.com", "USER")));

        mockMvc.perform(get("/auth/profile").with(jwtFor("skyler@gmail.com", "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("skyler@gmail.com"));
    }

    @Test
    void profile_returns404_whenAccountNoLongerExists() throws Exception {
        when(accountService.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        mockMvc.perform(get("/auth/profile").with(jwtFor("ghost@example.com", "USER")))
                .andExpect(status().isNotFound());
    }

    // ---------- PUT /auth/users/{id}/update-authorities (ADMIN only) ----------

    @Test
    void updateAuthorities_returns403_forNormalUser() throws Exception {
        mockMvc.perform(put("/auth/users/1/update-authorities")
                        .with(jwtFor("skyler@gmail.com", "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"authorities\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateAuthorities_returns200_forAdmin() throws Exception {
        when(accountService.findById(1L))
                .thenReturn(Optional.of(account(1L, "skyler@gmail.com", "USER")));

        mockMvc.perform(put("/auth/users/1/update-authorities")
                        .with(jwtFor("julian@gmail.com", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"authorities\":\"ADMIN USER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities").value("ADMIN USER"));
    }

    @Test
    void updateAuthorities_returns400_whenUserMissing() throws Exception {
        when(accountService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(put("/auth/users/99/update-authorities")
                        .with(jwtFor("julian@gmail.com", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"authorities\":\"USER\"}"))
                .andExpect(status().isBadRequest());
    }
}
