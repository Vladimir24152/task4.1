package com.itm.space.backendresources.IT.service;

import com.itm.space.backendresources.BaseIntegrationTest;
import com.itm.space.backendresources.api.request.UserRequest;
import com.itm.space.backendresources.api.response.UserResponse;
import com.itm.space.backendresources.exception.BackendResourcesException;
import com.itm.space.backendresources.service.UserServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestPropertySource(locations = "classpath:application-test.yml")
public class UserServiceImplIT extends BaseIntegrationTest {

    private static final UserRequest VALID_USER_REQUEST = new UserRequest("Vova","vova@mail.com","1234","Vova1","Malyshev");
    private static final UserRequest NOT_VALID_USER_REQUEST = new UserRequest("","vova@mail.com","1234","Vova1","Malyshev");

    @Autowired
    private UserServiceImpl userService;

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
    @DisplayName("Создание юзера при корректных данных")
    void whenValidUserRequest_thenUserIsCreatedInKeycloak() {
        userService.createUser(VALID_USER_REQUEST);

        List<UserRepresentation> users = keycloakAdmin.realm("ITM").users().search("Vova");

        assertFalse(users.isEmpty());
        assertEquals("vova@mail.com", users.get(0).getEmail());
    }

    @Test
    @DisplayName("Попытка добавить одного юзера 2 раза вызывает BackendResourcesException")
    void whenDuplicateUser_thenThrowBackendResourcesException() {
        userService.createUser(VALID_USER_REQUEST);

        BackendResourcesException ex = assertThrows(
                BackendResourcesException.class,
                () -> userService.createUser(VALID_USER_REQUEST)
        );
    }

    @Test
    @DisplayName("Проверка возвращаемого юзера")
    void whenUserExists_thenReturnUserResponse() {
        userService.createUser(VALID_USER_REQUEST);

        String id = keycloakAdmin.realm("ITM").users().search(VALID_USER_REQUEST.getUsername()).get(0).getId();

        UUID uuid = UUID.fromString(id);

        UserResponse response = userService.getUserById(uuid);
        assertEquals("vova@mail.com", response.getEmail());
    }

    @Test
    @DisplayName("должен бросать BackendResourcesException при несуществующем ID")
    void whenUserNotFound_thenThrowException() {
        UUID randomId = UUID.randomUUID();

        BackendResourcesException exception = assertThrows(
                BackendResourcesException.class,
                () -> userService.getUserById(randomId)
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getHttpStatus());
    }
}
