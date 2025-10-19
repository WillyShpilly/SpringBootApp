package com.user_service.springboot_rest.unit;

import com.user_service.springboot_rest.dto.UserRequestDTO;
import com.user_service.springboot_rest.dto.UserResponseDTO;
import com.user_service.springboot_rest.entity.User;
import com.user_service.springboot_rest.mapper.UserMapper;
import com.user_service.springboot_rest.repository.UserRepository;
import com.user_service.springboot_rest.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService Unit Tests")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private UserResponseDTO testUserResponseDTO;
    private UserRequestDTO testUserRequestDTO;
    private UserRequestDTO testUserUpdateRequestDTO;

    @BeforeEach
    void setUp() {
        testUser = new User("John Doe", "john.doe@example.com", 25);
        testUser.setId(1L);
        testUser.setCreated_at(LocalDateTime.now());

        testUserResponseDTO = new UserResponseDTO(
                1L,
                "John Doe",
                "john.doe@example.com",
                25,
                LocalDateTime.now()
        );

        testUserRequestDTO = new UserRequestDTO(
                "John Doe",
                "john.doe@example.com",
                25
        );

        testUserUpdateRequestDTO = new UserRequestDTO(
                "Jane Doe",
                "jane.doe@example.com",
                30
        );
    }

    @Test
    @DisplayName("Should get user by ID")
    void shouldGetUserById() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userMapper.toDTO(testUser)).thenReturn(testUserResponseDTO);

        UserResponseDTO result = userService.getUserById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("John Doe");
        assertThat(result.getEmail()).isEqualTo("john.doe@example.com");
        assertThat(result.getAge()).isEqualTo(25);

        verify(userRepository).findById(1L);
        verify(userMapper).toDTO(testUser);
    }

    @Test
    @DisplayName("Should throw exception when user not found by ID")
    void shouldThrowExceptionWhenUserNotFound() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(999L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("User not found with id: 999");

        verify(userRepository).findById(999L);
        verify(userMapper, never()).toDTO(any(User.class));
    }

    @Test
    @DisplayName("Should get all users")
    void shouldGetAllUsers() {
        User user2 = new User("Jane Smith", "jane.smith@example.com", 30);
        user2.setId(2L);

        List<User> users = Arrays.asList(testUser, user2);

        UserResponseDTO userResponseDTO2 = new UserResponseDTO(
                2L,
                "Jane Smith",
                "jane.smith@example.com",
                30,
                LocalDateTime.now()
        );

        List<UserResponseDTO> userResponseDTOs = Arrays.asList(testUserResponseDTO, userResponseDTO2);

        when(userRepository.findAll()).thenReturn(users);
        when(userMapper.toDTO(testUser)).thenReturn(testUserResponseDTO);
        when(userMapper.toDTO(user2)).thenReturn(userResponseDTO2);

        List<UserResponseDTO> result = userService.getAllUsers();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getName()).isEqualTo("John Doe");
        assertThat(result.get(1).getName()).isEqualTo("Jane Smith");

        verify(userRepository).findAll();
        verify(userMapper, times(2)).toDTO(any(User.class));
    }

    @Test
    @DisplayName("Should create new user")
    void shouldCreateUser() {

        User savedUser = new User("John Doe", "john.doe@example.com", 25);
        savedUser.setId(1L);
        savedUser.setCreated_at(LocalDateTime.now());

        when(userMapper.toEntity(testUserRequestDTO)).thenReturn(testUser);
        when(userRepository.save(testUser)).thenReturn(savedUser);
        when(userMapper.toDTO(savedUser)).thenReturn(testUserResponseDTO);

        UserResponseDTO result = userService.createUser(testUserRequestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("John Doe");
        assertThat(result.getEmail()).isEqualTo("john.doe@example.com");
        assertThat(result.getAge()).isEqualTo(25);

        verify(userMapper).toEntity(testUserRequestDTO);
        verify(userRepository).save(testUser);
        verify(userMapper).toDTO(savedUser);
    }

    @Test
    @DisplayName("Should update user")
    void shouldUpdateUser() {
        User updatedUser = new User("Jane Doe", "jane.doe@example.com", 30);
        updatedUser.setId(1L);
        updatedUser.setCreated_at(testUser.getCreated_at());

        UserResponseDTO updatedUserResponseDTO = new UserResponseDTO(
                1L,
                "Jane Doe",
                "jane.doe@example.com",
                30,
                testUser.getCreated_at()
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userRepository.save(testUser)).thenReturn(updatedUser);
        when(userMapper.toDTO(updatedUser)).thenReturn(updatedUserResponseDTO);

        UserResponseDTO result = userService.updateUser(1L, testUserUpdateRequestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Jane Doe");
        assertThat(result.getEmail()).isEqualTo("jane.doe@example.com");
        assertThat(result.getAge()).isEqualTo(30);

        verify(userRepository).findById(1L);
        verify(userMapper).updateEntityFromDTO(testUserUpdateRequestDTO, testUser);
        verify(userRepository).save(testUser);
        verify(userMapper).toDTO(updatedUser);
    }

    @Test
    @DisplayName("Should throw exception when updating non-existent user")
    void shouldThrowExceptionWhenUpdatingNonExistentUser() {

        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateUser(999L, testUserUpdateRequestDTO))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("User not found with id: 999");

        verify(userRepository).findById(999L);
        verify(userMapper, never()).updateEntityFromDTO(any(), any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should delete user")
    void shouldDeleteUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        doNothing().when(userRepository).delete(testUser);

        userService.deleteUser(1L);

        verify(userRepository).findById(1L);
        verify(userRepository).delete(testUser);
    }

    @Test
    @DisplayName("Should throw exception when deleting non-existent user")
    void shouldThrowExceptionWhenDeletingNonExistentUser() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.deleteUser(999L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("User not found with id: 999");

        verify(userRepository).findById(999L);
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    @DisplayName("Should handle empty user list")
    void shouldHandleEmptyUserList() {

        when(userRepository.findAll()).thenReturn(Arrays.asList());

        List<UserResponseDTO> result = userService.getAllUsers();

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(userRepository).findAll();
        verify(userMapper, never()).toDTO(any(User.class));
    }

    @Test
    @DisplayName("Should update user partially - only name")
    void shouldUpdateUserPartially() {
        UserRequestDTO partialUpdateDTO = new UserRequestDTO();
        partialUpdateDTO.setName("Updated Name");
        partialUpdateDTO.setEmail(testUser.getEmail());
        partialUpdateDTO.setAge(testUser.getAge());

        User updatedUser = new User("Updated Name", testUser.getEmail(), testUser.getAge());
        updatedUser.setId(1L);
        updatedUser.setCreated_at(testUser.getCreated_at());

        UserResponseDTO updatedUserResponseDTO = new UserResponseDTO(
                1L,
                "Updated Name",
                testUser.getEmail(),
                testUser.getAge(),
                testUser.getCreated_at()
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userRepository.save(testUser)).thenReturn(updatedUser);
        when(userMapper.toDTO(updatedUser)).thenReturn(updatedUserResponseDTO);

        UserResponseDTO result = userService.updateUser(1L, partialUpdateDTO);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Updated Name");
        assertThat(result.getEmail()).isEqualTo(testUser.getEmail());
        assertThat(result.getAge()).isEqualTo(testUser.getAge());

        verify(userRepository).findById(1L);
        verify(userMapper).updateEntityFromDTO(partialUpdateDTO, testUser);
        verify(userRepository).save(testUser);
    }

    @Test
    @DisplayName("Should verify method calls in correct order")
    void shouldVerifyMethodCallsInCorrectOrder() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userMapper.toDTO(testUser)).thenReturn(testUserResponseDTO);


        userService.getUserById(1L);


        var inOrder = inOrder(userRepository, userMapper);
        inOrder.verify(userRepository).findById(1L);
        inOrder.verify(userMapper).toDTO(testUser);
    }

    @Test
    @DisplayName("Should handle user creation with null fields")
    void shouldHandleUserCreationWithNullFields() {
        UserRequestDTO userWithNullFields = new UserRequestDTO();
        userWithNullFields.setName(null);
        userWithNullFields.setEmail(null);
        userWithNullFields.setAge(null);

        User userEntity = new User(null, null, null);

        when(userMapper.toEntity(userWithNullFields)).thenReturn(userEntity);
        when(userRepository.save(userEntity)).thenReturn(userEntity);
        when(userMapper.toDTO(userEntity)).thenReturn(new UserResponseDTO());

        UserResponseDTO result = userService.createUser(userWithNullFields);

        assertThat(result).isNotNull();

        verify(userMapper).toEntity(userWithNullFields);
        verify(userRepository).save(userEntity);
        verify(userMapper).toDTO(userEntity);
    }
}