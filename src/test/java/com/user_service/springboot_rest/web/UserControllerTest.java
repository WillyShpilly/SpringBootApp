package com.user_service.springboot_rest.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.user_service.springboot_rest.dto.UserRequestDTO;
import com.user_service.springboot_rest.dto.UserResponseDTO;
import com.user_service.springboot_rest.entity.User;
import com.user_service.springboot_rest.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("UserController REST API Tests")
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class UserControllerTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    private User testUser;
    private User testUser2;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(wac)
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();

        userRepository.deleteAll();

        testUser = new User("Ivan", "ivan@ivanoff.ru", 26);
        testUser2 = new User("Zulfia", "zulfia@zulfitova.ru", 33);

        testUser = userRepository.save(testUser);
        testUser2 = userRepository.save(testUser2);
    }

    @Test
    @DisplayName("POST /api/users - Should create user and return UserResponseDTO")
    void shouldCreateUser() throws Exception {
        var userRequestDTO = new UserRequestDTO("Malchish", "malchish@plohish.ru", 35);

        var result = mockMvc.perform(post("/api/users")
                        .content(objectMapper.writeValueAsString(userRequestDTO))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();

        var body = result.getResponse().getContentAsString();
        UserResponseDTO responseUser = objectMapper.readValue(body, UserResponseDTO.class);

        assertThat(responseUser.getId()).isNotNull();
        assertThat(responseUser.getName()).isEqualTo("Malchish");
        assertThat(responseUser.getEmail()).isEqualTo("malchish@plohish.ru");
        assertThat(responseUser.getAge()).isEqualTo(35);
        assertThat(responseUser.getCreated_at()).isNotNull();

        var savedUser = userRepository.findById(responseUser.getId());
        assertThat(savedUser).isPresent();
        assertThat(savedUser.get().getName()).isEqualTo("Malchish");
    }

    @Test
    @DisplayName("GET /api/users/{id} - Should return user by ID")
    void shouldGetUser() throws Exception {
        var result = mockMvc.perform(get("/api/users/{id}", testUser.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();

        var body = result.getResponse().getContentAsString();
        UserResponseDTO responseUser = objectMapper.readValue(body, UserResponseDTO.class);

        assertThat(responseUser.getId()).isEqualTo(testUser.getId());
        assertThat(responseUser.getName()).isEqualTo("Ivan");
        assertThat(responseUser.getEmail()).isEqualTo("ivan@ivanoff.ru");
        assertThat(responseUser.getAge()).isEqualTo(26);
        assertThat(responseUser.getCreated_at()).isNotNull();
    }

    @Test
    @DisplayName("GET /api/users/{id} - Should return 404 for non-existent user")
    void shouldReturnNotFoundForNonExistentUser() throws Exception {
        mockMvc.perform(get("/api/users/{id}", 999L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /api/users/{id} - Should update user by ID and return UserResponseDTO")
    void shouldUpdateUser() throws Exception {
        var userRequestDTO = new UserRequestDTO("IvanUpdated", "ivan.updated@ivanoff.ru", 27);

        var result = mockMvc.perform(put("/api/users/{id}", testUser.getId())
                        .content(objectMapper.writeValueAsString(userRequestDTO))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();

        var body = result.getResponse().getContentAsString();
        UserResponseDTO responseUser = objectMapper.readValue(body, UserResponseDTO.class);

        assertThat(responseUser.getId()).isEqualTo(testUser.getId());
        assertThat(responseUser.getName()).isEqualTo("IvanUpdated");
        assertThat(responseUser.getEmail()).isEqualTo("ivan.updated@ivanoff.ru");
        assertThat(responseUser.getAge()).isEqualTo(33);
        assertThat(responseUser.getCreated_at()).isNotNull();

        var updatedUser = userRepository.findById(testUser.getId());
        assertThat(updatedUser).isPresent();
        assertThat(updatedUser.get().getName()).isEqualTo("IvanUpdated");
        assertThat(updatedUser.get().getEmail()).isEqualTo("ivan.updated@ivanoff.ru");
        assertThat(updatedUser.get().getAge()).isEqualTo(33);
    }

    @Test
    @DisplayName("PUT /api/users/{id} - Should return 404 when updating non-existent user")
    void shouldReturnNotFoundWhenUpdatingNonExistentUser() throws Exception {
        var userRequestDTO = new UserRequestDTO("NonExistent", "nonexistent@example.com", 33);

        mockMvc.perform(put("/api/users/{id}", 999L)
                        .content(objectMapper.writeValueAsString(userRequestDTO))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/users/{id} - Should delete user by ID")
    void shouldDeleteUser() throws Exception {
        mockMvc.perform(delete("/api/users/{id}", testUser.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        var user = userRepository.findById(testUser.getId());
        assertThat(user).isEmpty();
    }

    @Test
    @DisplayName("DELETE /api/users/{id} - Should return 404 when deleting non-existent user")
    void shouldReturnNotFoundWhenDeletingNonExistentUser() throws Exception {
        mockMvc.perform(delete("/api/users/{id}", 999L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/users - Should return all users")
    void shouldGetAllUsers() throws Exception {
        var result = mockMvc.perform(get("/api/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();

        var body = result.getResponse().getContentAsString();
        UserResponseDTO[] responseUsers = objectMapper.readValue(body, UserResponseDTO[].class);

        assertThat(responseUsers).hasSize(2);

        var userNames = List.of(responseUsers[0].getName(), responseUsers[1].getName());
        assertThat(userNames).contains("Ivan", "Zulfia");

        var userEmails = List.of(responseUsers[0].getEmail(), responseUsers[1].getEmail());
        assertThat(userEmails).contains("ivan@ivanoff.ru", "zulfia@zulfitova.ru");
    }

    @Test
    @DisplayName("POST /api/users - Should return 400 for invalid input")
    void shouldReturnBadRequestForInvalidInput() throws Exception {
        var invalidUserRequestDTO = new UserRequestDTO("", "invalid-email", -5);

        mockMvc.perform(post("/api/users")
                        .content(objectMapper.writeValueAsString(invalidUserRequestDTO))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/users/{id} - Should return 400 for invalid input")
    void shouldReturnBadRequestForInvalidInputOnUpdate() throws Exception {
        var invalidUserRequestDTO = new UserRequestDTO("", "invalid-email", -5);

        mockMvc.perform(put("/api/users/{id}", testUser.getId())
                        .content(objectMapper.writeValueAsString(invalidUserRequestDTO))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/users - Should handle duplicate email")
    void shouldHandleDuplicateEmail() throws Exception {
        // Пытаемся создать пользователя с существующим email
        var duplicateEmailUser = new UserRequestDTO("Duplicate", "ivan@ivanoff.ru", 33);

        mockMvc.perform(post("/api/users")
                        .content(objectMapper.writeValueAsString(duplicateEmailUser))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        assertThat(userRepository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("GET /api/users - Should return empty list when no users exist")
    void shouldReturnEmptyListWhenNoUsersExist() throws Exception {
        userRepository.deleteAll();

        var result = mockMvc.perform(get("/api/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();

        var body = result.getResponse().getContentAsString();
        UserResponseDTO[] responseUsers = objectMapper.readValue(body, UserResponseDTO[].class);

        assertThat(responseUsers).isEmpty();
    }

    @Test
    @DisplayName("Should perform full CRUD lifecycle")
    void shouldPerformFullCrudLifecycle() throws Exception {
        var createDTO = new UserRequestDTO("Test User", "test@example.com", 25);

        var createResult = mockMvc.perform(post("/api/users")
                        .content(objectMapper.writeValueAsString(createDTO))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        var createdUser = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                UserResponseDTO.class
        );
        Long userId = createdUser.getId();

        mockMvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("test@example.com"));

        var updateDTO = new UserRequestDTO("Updated User", "updated@example.com", 26);

        mockMvc.perform(put("/api/users/{id}", userId)
                        .content(objectMapper.writeValueAsString(updateDTO))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated User"));

        mockMvc.perform(delete("/api/users/{id}", userId))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isNotFound());
    }
}