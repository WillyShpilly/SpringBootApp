package com.user_service.springboot_rest.repository;

import com.user_service.springboot_rest.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Testcontainers
@DisplayName("UserRepository Integration Tests")
class UserRepositoryTest {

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
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    private User testUser1;
    private User testUser2;
    private User testUser3;

    @BeforeEach
    void setUp() {
        entityManager.clear();

        // Создаем тестовых пользователей через конструкторы
        testUser1 = new User("John Doe", "john.doe@example.com", 25);
        testUser2 = new User("Jane Smith", "jane.smith@example.com", 30);
        testUser3 = new User("Bob Johnson", "bob.johnson@example.com", 35);

        // Сохраняем через entityManager для контроля
        entityManager.persist(testUser1);
        entityManager.persist(testUser2);
        entityManager.persist(testUser3);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("Should find user by ID")
    void shouldFindUserById() {
        Optional<User> foundUser = userRepository.findById(testUser1.getId());

        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getName()).isEqualTo("John Doe");
        assertThat(foundUser.get().getEmail()).isEqualTo("john.doe@example.com");
        assertThat(foundUser.get().getAge()).isEqualTo(25);
        assertThat(foundUser.get().getCreated_at()).isNotNull();
    }

    @Test
    @DisplayName("Should return empty Optional for ID that does not exist")
    void shouldReturnEmptyOptionalForNonExistentId() {
        Optional<User> foundUser = userRepository.findById(999L);

        assertThat(foundUser).isEmpty();
    }

    @Test
    @DisplayName("Should save user")
    void shouldSaveUser() {
        User newUser = new User("New User", "new.user@example.com", 28);

        User savedUser = userRepository.save(newUser);
        entityManager.flush();
        entityManager.clear();

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getName()).isEqualTo("New User");
        assertThat(savedUser.getEmail()).isEqualTo("new.user@example.com");
        assertThat(savedUser.getAge()).isEqualTo(28);
        assertThat(savedUser.getCreated_at()).isNotNull();

        Optional<User> foundUser = userRepository.findById(savedUser.getId());
        assertThat(foundUser).isPresent();
    }

    @Test
    @DisplayName("Should update user")
    void shouldUpdateUser() {
        User originalUser = userRepository.findById(testUser1.getId()).orElseThrow();
        String originalEmail = originalUser.getEmail();
        LocalDateTime originalCreatedAt = originalUser.getCreated_at();

        originalUser.setName("John Updated");
        originalUser.setAge(33);
        userRepository.save(originalUser);
        entityManager.flush();
        entityManager.clear();

        User foundUser = userRepository.findById(testUser1.getId()).orElseThrow();

        assertThat(foundUser.getName()).isEqualTo("John Updated");
        assertThat(foundUser.getAge()).isEqualTo(33);
        assertThat(foundUser.getEmail()).isEqualTo(originalEmail);
        assertThat(foundUser.getCreated_at()).isEqualTo(originalCreatedAt);
    }

    @Test
    @DisplayName("Should delete user")
    void shouldDeleteUser() {
        Long userId = testUser1.getId();

        userRepository.deleteById(userId);
        entityManager.flush();
        entityManager.clear();

        Optional<User> foundUser = userRepository.findById(userId);
        assertThat(foundUser).isEmpty();
    }

    @Test
    @DisplayName("Should check if user exists")
    void shouldCheckUserExistence() {
        assertThat(userRepository.existsById(testUser1.getId())).isTrue();
        assertThat(userRepository.existsById(999L)).isFalse();
    }

    @Test
    @DisplayName("Should find all users")
    void shouldFindAllUsers() {
        List<User> users = userRepository.findAll();

        assertThat(users).hasSize(3);
        assertThat(users).extracting(User::getName)
                .containsExactlyInAnyOrder("John Doe", "Jane Smith", "Bob Johnson");
        assertThat(users).extracting(User::getEmail)
                .containsExactlyInAnyOrder("john.doe@example.com", "jane.smith@example.com", "bob.johnson@example.com");
    }

    @Test
    @DisplayName("Should find user with pagination")
    void shouldFindUsersWithPagination() {
        Pageable pageable = PageRequest.of(0, 2, Sort.by("name"));

        Page<User> userPage = userRepository.findAll(pageable);

        assertThat(userPage.getContent()).hasSize(2);
        assertThat(userPage.getTotalElements()).isEqualTo(3);
        assertThat(userPage.getTotalPages()).isEqualTo(2);
        assertThat(userPage.getContent()).extracting(User::getName)
                .containsExactly("Bob Johnson", "Jane Smith"); // Сортировка по name asc
    }

    @Test
    @DisplayName("Should find users by specification (by age)")
    void shouldFindUsersBySpecification() {
        Specification<User> spec = (root, query, cb) ->
                cb.greaterThan(root.get("age"), 25);

        List<User> users = userRepository.findAll(spec);

        assertThat(users).hasSize(2);
        assertThat(users).extracting(User::getName)
                .containsExactlyInAnyOrder("Jane Smith", "Bob Johnson");
    }

    @Test
    @DisplayName("Should find users with specification and pagination")
    void shouldFindUsersBySpecificationWithPagination() {
        Specification<User> spec = (root, query, cb) ->
                cb.like(cb.lower(root.get("name")), "%j%");

        Pageable pageable = PageRequest.of(0, 2);

        Page<User> userPage = userRepository.findAll(spec, pageable);

        assertThat(userPage.getContent()).hasSize(2);
        assertThat(userPage.getContent()).extracting(User::getName)
                .containsExactlyInAnyOrder("John Doe", "Jane Smith");
    }

    @Test
    @DisplayName("Should find users by name (case insensitive)")
    void shouldFindUsersByNameCaseInsensitive() {
        Specification<User> spec = (root, query, cb) ->
                cb.like(cb.lower(root.get("name")), "%john%");

        List<User> users = userRepository.findAll(spec);

        assertThat(users).hasSize(2);
        assertThat(users).extracting(User::getName)
                .containsExactlyInAnyOrder("John Doe", "Bob Johnson");
    }

    @Test
    @DisplayName("Should find users by range of age")
    void shouldFindUsersByAgeRange() {
        Specification<User> spec = (root, query, cb) ->
                cb.and(
                        cb.greaterThanOrEqualTo(root.get("age"), 25),
                        cb.lessThanOrEqualTo(root.get("age"), 30)
                );

        List<User> users = userRepository.findAll(spec);

        assertThat(users).hasSize(2);
        assertThat(users).extracting(User::getName)
                .containsExactlyInAnyOrder("John Doe", "Jane Smith");
    }

    @Test
    @DisplayName("Should find users by email")
    void shouldFindUsersByEmail() {
        Specification<User> spec = (root, query, cb) ->
                cb.equal(root.get("email"), "john.doe@example.com");

        List<User> users = userRepository.findAll(spec);

        assertThat(users).hasSize(1);
        assertThat(users.get(0).getName()).isEqualTo("John Doe");
    }

    @Test
    @DisplayName("Should check unique constraint for email")
    void shouldCheckEmailUniqueness() {
        // Создаем пользователя с существующим email
        User duplicateEmailUser = new User("Duplicate User", "john.doe@example.com", 40);

        // Пытаемся сохранить - должно выбросить исключение
        assertThatThrownBy(() -> {
            entityManager.persist(duplicateEmailUser);
            entityManager.flush();
        }).isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("Should count all users")
    void shouldCountAllUsers() {
        long count = userRepository.count();

        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Should delete all users")
    void shouldDeleteAllUsers() {
        userRepository.deleteAll();
        entityManager.flush();
        entityManager.clear();

        List<User> users = userRepository.findAll();
        assertThat(users).isEmpty();
    }

    @Test
    @DisplayName("Should find users sorted by creation date")
    void shouldFindUsersSortedByCreationDate() {
        // Очищаем и пересоздаем пользователей с разными датами создания
        userRepository.deleteAll();
        entityManager.flush();

        User user1 = new User("User1", "user1@example.com", 20);
        User user2 = new User("User2", "user2@example.com", 25);
        User user3 = new User("User3", "user3@example.com", 30);

        entityManager.persist(user1);
        entityManager.flush();
        // Небольшая задержка для разных временных меток
        try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        entityManager.persist(user2);
        entityManager.flush();
        try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        entityManager.persist(user3);
        entityManager.flush();
        entityManager.clear();

        List<User> users = userRepository.findAll(Sort.by(Sort.Direction.DESC, "created_at"));

        assertThat(users).hasSize(3);
        assertThat(users.get(0).getName()).isEqualTo("User3");
        assertThat(users.get(1).getName()).isEqualTo("User2");
        assertThat(users.get(2).getName()).isEqualTo("User1");
    }
}