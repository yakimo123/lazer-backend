package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateUserRequest;
import com.laserorder.backend.dto.response.UserResponse;
import com.laserorder.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    
    UserResponse toResponse(User entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "balance", constant = "0")
    @Mapping(target = "role", constant = "USER") // Default role
    User toEntity(CreateUserRequest request);
}
