package com.itm.space.backendresources.IT.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itm.space.backendresources.BaseIntegrationTest;
import com.itm.space.backendresources.api.request.UserRequest;
import com.itm.space.backendresources.service.UserService;
import org.junit.jupiter.api.*;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@TestPropertySource(locations = "classpath:application-test.yml")
class UserControllerIT extends BaseIntegrationTest {

    private static final UserRequest VALID_USER_REQUEST = new UserRequest("Vova","vova@mail.com","1234","Vova1","Malyshev");
    private static final UserRequest NOT_VALID_USER_REQUEST = new UserRequest("","vova@mail.com","1234","Vova1","Malyshev");

    @Autowired
    private ObjectMapper objectMapper;

    private static Keycloak keycloakAdmin;

    @BeforeAll
    static void setUpKeycloakAdmin() {
        keycloakAdmin = KeycloakBuilder.builder()
                .serverUrl("http://localhost:8080/auth")
                .realm("master")
                .grantType(OAuth2Constants.PASSWORD)
                .clientId("admin-cli")
                .username("admin")
                .password("admin")
                .build();
    }

    @AfterEach
    void cleanUp() {
        keycloakAdmin.realm("ITM")
                .users()
                .search("Vova")
                .forEach(u -> keycloakAdmin.realm("ITM").users().get(u.getId()).remove());
    }

    @Test
    @WithMockUser(username = "test", roles = "MODERATOR")
    @DisplayName(value = "Добавление юзера при корректных данных")
    void whenUserRequestIsValidControllerReturn200() throws Exception {
        String json = objectMapper.writeValueAsString(VALID_USER_REQUEST);

        ResultActions result = mvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));

        result.andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "test", roles = "MODERATOR")
    @DisplayName(value = "Если юзер уже существует - ожидаем 409")
    void whenUserAlreadyExistsMustReturn409() throws Exception {
        String json = objectMapper.writeValueAsString(VALID_USER_REQUEST);

        mvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());

        mvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "test", roles = "MODERATOR")
    @DisplayName(value = "Добавление юзера при некорректных данных")
    void whenUserRequestIsNotValidControllerReturn400() throws Exception {
        String json = objectMapper.writeValueAsString(NOT_VALID_USER_REQUEST);

        ResultActions result = mvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));

        result.andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test", roles = "MODERATOR")
    @DisplayName(value = "получение error при пробросе исключения")
    void whenUserServiceReturnExceptionControllerReturnError() throws Exception {
        String nonExistentUserId = UUID.randomUUID().toString();

        ResultActions result = mvc.perform(get("/api/users/{id}", nonExistentUserId)
                .contentType(MediaType.APPLICATION_JSON));

        result.andExpect(status().is(500));
    }

    @Test
    @WithMockUser(username = "test", roles = "MODERATOR")
    void whenUserRoleIsModeratorReturn200andUsername() throws Exception {
        ResultActions result = mvc.perform(get("/api/users/hello"));

        result.andExpect(status().isOk());
        result.andExpect(content().string("test"));
    }

    @Test
    @WithMockUser(username = "test", roles = "USER")
    void whenUserRoleIsUserReturn400() throws Exception {
        ResultActions result = mvc.perform(get("/api/users/hello"));

        result.andExpect(status().isForbidden());
    }
}