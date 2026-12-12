package pos.com.userservice.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import pos.com.userservice.dto.PermissionRequest;
import pos.com.userservice.dto.PermissionResponse;
import pos.com.userservice.entity.PermissionEntity;

@Mapper(uses = RequestText.class)
public interface PermissionMapper {

    PermissionResponse toResponse(PermissionEntity permission);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "code", source = "code")
    @Mapping(target = "description", source = "request.description")
    void update(PermissionRequest request, String code, @MappingTarget PermissionEntity permission);
}
