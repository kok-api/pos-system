package pos.com.userservice.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import pos.com.userservice.dto.RoleRequest;
import pos.com.userservice.dto.RoleResponse;
import pos.com.userservice.entity.PermissionEntity;
import pos.com.userservice.entity.RoleEntity;

import java.util.List;

@Mapper(uses = {PermissionMapper.class, RequestText.class})
public interface RoleMapper {

    @Mapping(target = "permissions", source = "permissions")
    RoleResponse toResponse(RoleEntity role, List<PermissionEntity> permissions);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "code", source = "code")
    @Mapping(target = "description", source = "request.description")
    void update(RoleRequest request, String code, @MappingTarget RoleEntity role);
}
