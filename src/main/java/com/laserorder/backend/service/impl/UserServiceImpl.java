package com.laserorder.backend.service.impl;


import com.laserorder.backend.entity.User;
import com.laserorder.backend.exception.UserNotFoundException;
import com.laserorder.backend.mapper.UserMapper;
import com.laserorder.backend.repository.UserRepository;
import com.laserorder.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public com.laserorder.backend.model.User createUser(com.laserorder.backend.model.User model) {
        log.info("Creating user with email={}", model.getEmail());

        if (userRepository.existsByEmail(model.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User entity = userMapper.toEntity(model);
        // Note: Password encoding should generally happen here
        return userMapper.toModel(userRepository.save(entity));
    }

    @Override
    public com.laserorder.backend.model.User getUserById(Long id) {
        return userRepository.findById(id)
            .map(userMapper::toModel)
            .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
    }

    @Override
    public List<com.laserorder.backend.model.User> getAllUsers() {
        return userRepository.findAll().stream()
            .map(userMapper::toModel)
            .collect(Collectors.toList());
    }
}
