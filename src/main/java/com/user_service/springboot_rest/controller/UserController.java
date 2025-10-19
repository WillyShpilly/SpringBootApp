package com.user_service.springboot_rest.controller;

import com.user_service.springboot_rest.dto.UserRequestDTO;
import com.user_service.springboot_rest.dto.UserResponseDTO;
import com.user_service.springboot_rest.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponseDTO> getAllUsers() {
        logger.info("GET /api/users - Getting all users");
        return userService.getAllUsers();
    }

    @GetMapping("/{id}")
    public UserResponseDTO getUserById(@PathVariable Long id) {
        logger.info("GET /api/users/{} - Getting user by id", id);
        return userService.getUserById(id);
    }

    @PostMapping
    public UserResponseDTO createUser(@RequestBody UserRequestDTO userDTO) {
        logger.info("POST /api/users - Creating new user: {}", userDTO.getEmail());
        return userService.createUser(userDTO);
    }

    @PutMapping("/{id}")
    public UserResponseDTO updateUser(@PathVariable Long id, @RequestBody UserRequestDTO userDTO) {
        logger.info("PUT /api/users/{} - Updating user", id);
        return userService.updateUser(id, userDTO);
    }

    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable Long id) {
        logger.info("DELETE /api/users/{} - Deleting user", id);
        userService.deleteUser(id);
    }
}