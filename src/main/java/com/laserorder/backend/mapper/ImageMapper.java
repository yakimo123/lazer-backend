package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateImageRequest;
import com.laserorder.backend.dto.response.ImageResponse;
import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface ImageMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", source = "userId", qualifiedByName = "mapUser")
    @Mapping(target = "parentImage", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "categories", ignore = true)
    Image toEntity(CreateImageRequest request);

    @Mapping(target = "userId", source = "user.id")
    ImageResponse toResponse(Image image);

    @Named("mapUser")
    default User mapUser(Long id) {
        if (id == null) return null;
        return User.builder().id(id).build();
    }
}
