package com.user_service.springboot_rest.service;

import com.user_service.springboot_rest.dto.UserRequestDTO;
import com.user_service.springboot_rest.dto.UserResponseDTO;
import com.user_service.springboot_rest.entity.User;
import com.user_service.springboot_rest.mapper.UserMapper;
import com.user_service.springboot_rest.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public List<UserResponseDTO> getAllUsers() {
        logger.info("Getting all users");
        List<UserResponseDTO> users = userRepository.findAll().stream()
                .map(userMapper::toDTO)
                .collect(Collectors.toList());
        logger.debug("Retrieved {} users", users.size());
        return users;
    }

    public UserResponseDTO getUserById(Long id) {
        logger.info("Getting user by id: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    logger.error("User not found with id: {}", id);
                    return new RuntimeException("User not found with id: " + id);
                });
        logger.debug("User found: {}", user.getEmail());
        return userMapper.toDTO(user);
    }

    public UserResponseDTO createUser(UserRequestDTO userDTO) {
        logger.info("Creating new user: {}", userDTO.getEmail());
        User user = userMapper.toEntity(userDTO);
        User savedUser = userRepository.save(user);
        logger.info("User created successfully with id: {}", savedUser.getId());
        return userMapper.toDTO(savedUser);
    }

    public UserResponseDTO updateUser(Long id, UserRequestDTO userDTO) {
        logger.info("Updating user with id: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    logger.error("User not found for update with id: {}", id);
                    return new RuntimeException("User not found with id: " + id);
                });

        logger.debug("Updating user data - name: {}, email: {}, age: {}",
                userDTO.getName(), userDTO.getEmail(), userDTO.getAge());

        userMapper.updateEntityFromDTO(userDTO, user);
        User updatedUser = userRepository.save(user);

        logger.info("User updated successfully with id: {}", id);
        return userMapper.toDTO(updatedUser);
    }

    public void deleteUser(Long id) {
        logger.info("Deleting user with id: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    logger.error("User not found for deletion with id: {}", id);
                    return new RuntimeException("User not found with id: " + id);
                });
        userRepository.delete(user);
        logger.info("User deleted successfully with id: {}", id);
    }
}