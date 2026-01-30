package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateUserRequest;
import com.laserorder.backend.dto.response.UserResponse;
import com.laserorder.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "balance", constant = "0.0") // Default balance
    @Mapping(target = "role", constant = "CUSTOMER") // Default role
    @Mapping(target = "createdAt", ignore = true) // Handled by @CreatedDate
    User toEntity(CreateUserRequest request);

    UserResponse toResponse(User user);
}
