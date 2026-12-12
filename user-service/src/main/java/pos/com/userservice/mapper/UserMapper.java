package pos.com.userservice.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import pos.com.userservice.dto.RegisterRequest;
import pos.com.userservice.dto.UpdateUserRequest;
import pos.com.userservice.dto.UserResponse;
import pos.com.userservice.entity.UserEntity;

@Mapper(uses = RequestText.class)
public interface UserMapper {

    @Mapping(target = "roleId", source = "role.id")
    @Mapping(target = "roleName", source = "role.name")
    @Mapping(target = "fileMediaId", expression = "java(user.getProfileImage() == null ? user.getFileMediaId() : user.getProfileImage().getId())")
    @Mapping(target = "imagePath", source = "profileImage.filePath")
    UserResponse toResponse(UserEntity user);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "firstName", qualifiedByName = "trimToNull")
    @Mapping(target = "lastName", qualifiedByName = "trimToNull")
    @Mapping(target = "phoneNumber", qualifiedByName = "trimToNull")
    @Mapping(target = "gender", qualifiedByName = "trimToNull")
    void update(UpdateUserRequest request, @MappingTarget UserEntity user);

    @InheritConfiguration(name = "update")
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateMultipart(UpdateUserRequest request, @MappingTarget UserEntity user);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "firstName", qualifiedByName = "trimToNull")
    @Mapping(target = "lastName", qualifiedByName = "trimToNull")
    @Mapping(target = "phoneNumber", qualifiedByName = "trimToNull")
    void applyRegistrationProfile(RegisterRequest request, @MappingTarget UserEntity user);
}
