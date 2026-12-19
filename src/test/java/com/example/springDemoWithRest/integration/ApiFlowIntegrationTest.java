package com.example.springDemoWithRest.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Full-stack test: real security, real JWTs, real JPA on in-memory H2.
 * Users skyler@gmail.com (USER) and julian@gmail.com (ADMIN USER), both with password
 * "password", come from your SeedData class, which runs when the context starts.
 *
 * Rule for this class: don't change seeded users here (e.g. update-authorities),
 * because all tests share one database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = body.replaceAll(".*\"tokenString\"\\s*:\\s*\"([^\"]+)\".*", "$1");
        assertThat(token.split("\\.")).hasSize(3); // a JWT has 3 parts
        return token;
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    void login_withSeededUser_returnsAJwt() throws Exception {
        login("skyler@gmail.com", "password");
    }

    @Test
    void login_withWrongPassword_returns400() throws Exception {
        mockMvc.perform(post("/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"skyler@gmail.com\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/auth/profile")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withGarbageToken_returns401() throws Exception {
        mockMvc.perform(get("/auth/profile").header(HttpHeaders.AUTHORIZATION, bearer("not.a.real-token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profile_withValidToken_returnsMyAccount() throws Exception {
        String token = login("skyler@gmail.com", "password");

        mockMvc.perform(get("/auth/profile").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("skyler@gmail.com"));
    }

    @Test
    void register_thenLoginWithTheNewAccount() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";

        mockMvc.perform(post("/auth/users/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated());

        String token = login(email, "secret123");

        mockMvc.perform(get("/auth/profile").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void normalUser_cannotUpdateAuthorities_returns403() throws Exception {
        String token = login("skyler@gmail.com", "password");

        mockMvc.perform(put("/auth/users/1/update-authorities")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"authorities\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void albumFlow_ownerCanCreateAndRead_otherUserIsForbidden() throws Exception {
        String skylerToken = login("skyler@gmail.com", "password");
        String julianToken = login("julian@gmail.com", "password");

        // create
        String created = mockMvc.perform(post("/album/albums/add")
                        .header(HttpHeaders.AUTHORIZATION, bearer(skylerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Holiday\",\"description\":\"Goa trip\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Holiday"))
                .andReturn().getResponse().getContentAsString();
        long albumId = Long.parseLong(created.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1"));

        // owner can read it
        mockMvc.perform(get("/album/albums/" + albumId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(skylerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Holiday"));

        // it appears in the owner's list
        String list = mockMvc.perform(get("/album/albums")
                        .header(HttpHeaders.AUTHORIZATION, bearer(skylerToken)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(list).contains("Holiday");

        // another user (even an admin) cannot read it
        mockMvc.perform(get("/album/albums/" + albumId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(julianToken)))
                .andExpect(status().isForbidden());
    }
}
