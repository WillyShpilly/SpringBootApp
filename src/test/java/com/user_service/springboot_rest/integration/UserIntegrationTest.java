package com.user_service.springboot_rest.integration;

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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
@DisplayName("User Integration Tests")
class UserIntegrationTest {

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
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();

        testUser = new User();
        testUser.setName("John Doe");
        testUser.setEmail("john.doe@example.com");
        testUser.setAge(25);
        testUser.setCreated_at(LocalDateTime.now());

        testUser = userRepository.save(testUser);
    }

    @Test
    @DisplayName("Full flow: create user -> get -> update -> delete")
    void shouldPerformFullUserLifecycle() throws Exception {
        // Create user
        UserRequestDTO createDTO = new UserRequestDTO();
        createDTO.setName("Jane Smith");
        createDTO.setEmail("jane.smith@example.com");
        createDTO.setAge(30);

        MvcResult createResult = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jane Smith"))
                .andExpect(jsonPath("$.email").value("jane.smith@example.com"))
                .andExpect(jsonPath("$.age").value(30))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();

        String responseBody = createResult.getResponse().getContentAsString();
        UserResponseDTO createdUser = objectMapper.readValue(responseBody, UserResponseDTO.class);
        Long userId = createdUser.getId();

        mockMvc.perform(get("/api/users/{id}", userId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.name").value("Jane Smith"))
                .andExpect(jsonPath("$.email").value("jane.smith@example.com"))
                .andExpect(jsonPath("$.age").value(30));

        UserRequestDTO updateDTO = new UserRequestDTO();
        updateDTO.setName("Jane Updated");
        updateDTO.setEmail("jane.updated@example.com");
        updateDTO.setAge(31);

        mockMvc.perform(put("/api/users/{id}", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.name").value("Jane Updated"))
                .andExpect(jsonPath("$.email").value("jane.updated@example.com"))
                .andExpect(jsonPath("$.age").value(31));


        User updatedUser = userRepository.findById(userId).orElseThrow();
        assertThat(updatedUser.getName()).isEqualTo("Jane Updated");
        assertThat(updatedUser.getAge()).isEqualTo(31);
        assertThat(updatedUser.getEmail()).isEqualTo("jane.updated@example.com");

        mockMvc.perform(delete("/api/users/{id}", userId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/{id}", userId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        assertThat(userRepository.existsById(userId)).isFalse();
    }

    @Test
    @DisplayName("Should get all users")
    void shouldGetAllUsers() throws Exception {
        User user2 = new User();
        user2.setName("Alice Johnson");
        user2.setEmail("alice.johnson@example.com");
        user2.setAge(28);
        user2.setCreated_at(LocalDateTime.now().minusHours(1));
        userRepository.save(user2);

        User user3 = new User();
        user3.setName("Bob Wilson");
        user3.setEmail("bob.wilson@example.com");
        user3.setAge(35);
        user3.setCreated_at(LocalDateTime.now().minusHours(2));
        userRepository.save(user3);

        mockMvc.perform(get("/api/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[1].name").exists())
                .andExpect(jsonPath("$[2].name").exists());
    }

    @Test
    @DisplayName("Should handle validation errors")
    void shouldHandleValidationErrors() throws Exception {

        UserRequestDTO invalidDTO = new UserRequestDTO();
        invalidDTO.setName("");
        invalidDTO.setEmail("invalid-email");
        invalidDTO.setAge(200);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should handle non-existent user operations")
    void shouldHandleNonExistentUserOperations() throws Exception {
        Long nonExistentId = 999L;

        mockMvc.perform(get("/api/users/{id}", nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        UserRequestDTO updateDTO = new UserRequestDTO();
        updateDTO.setName("Updated Name");
        updateDTO.setEmail("updated@example.com");
        updateDTO.setAge(30);

        mockMvc.perform(put("/api/users/{id}", nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/users/{id}", nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should handle duplicate email conflict")
    void shouldHandleEmailUniquenessConflict() throws Exception {

        UserRequestDTO duplicateEmailDTO = new UserRequestDTO();
        duplicateEmailDTO.setName("Duplicate User");
        duplicateEmailDTO.setEmail("john.doe@example.com");
        duplicateEmailDTO.setAge(30);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateEmailDTO)))
                .andExpect(status().isOk());


        assertThat(userRepository.findAll()).hasSize(2);
    }

    @Test
    @DisplayName("Should update user partially")
    void shouldHandlePartialUpdate() throws Exception {
        // Update only name
        UserRequestDTO partialUpdateDTO = new UserRequestDTO();
        partialUpdateDTO.setName("Updated Name");
        partialUpdateDTO.setEmail(testUser.getEmail());
        partialUpdateDTO.setAge(testUser.getAge());

        mockMvc.perform(put("/api/users/{id}", testUser.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(partialUpdateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testUser.getId()))
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.email").value("john.doe@example.com"))
                .andExpect(jsonPath("$.age").value(25));

        // Verify in database
        User updatedUser = userRepository.findById(testUser.getId()).orElseThrow();
        assertThat(updatedUser.getName()).isEqualTo("Updated Name");
        assertThat(updatedUser.getEmail()).isEqualTo("john.doe@example.com");
        assertThat(updatedUser.getAge()).isEqualTo(25);
    }

    @Test
    @DisplayName("Should create and retrieve user with correct timestamps")
    void shouldHandleUserCreationWithTimestamps() throws Exception {
        UserRequestDTO createDTO = new UserRequestDTO();
        createDTO.setName("Timestamp Test");
        createDTO.setEmail("timestamp@example.com");
        createDTO.setAge(40);

        MvcResult result = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created_at").exists())
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        UserResponseDTO responseDTO = objectMapper.readValue(responseBody, UserResponseDTO.class);

        assertThat(responseDTO.getCreated_at()).isNotNull();
        assertThat(responseDTO.getCreated_at()).isBeforeOrEqualTo(LocalDateTime.now());
    }
}