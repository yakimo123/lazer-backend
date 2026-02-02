package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateUserRequest;
import com.laserorder.backend.dto.response.UserResponse;

import java.util.List;

public interface UserService {
    UserResponse createUser(CreateUserRequest request);
    UserResponse getUserById(Long id);
    List<UserResponse> getAllUsers();
}
