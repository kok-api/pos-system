package pos.com.userservice.service;

import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.ConflictException;
import pos.com.common.exception.httpstatus.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.dto.RoleRequest;
import pos.com.userservice.dto.RoleResponse;
import pos.com.userservice.entity.PermissionEntity;
import pos.com.userservice.entity.RoleEntity;
import pos.com.userservice.mapper.RoleMapper;
import pos.com.userservice.repository.PermissionRepository;
import pos.com.userservice.repository.RoleRepository;
import pos.com.userservice.repository.UserRepository;
import pos.com.common.service.BaseService;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class RoleService extends BaseService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final RoleMapper mapper;

    public RoleService(RoleRepository roleRepository, PermissionRepository permissionRepository,
                       UserRepository userRepository, RoleMapper mapper) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Transactional
    public StructureRS create(RoleRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (roleRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException(MessageConstant.CONFLICT);
        }
        RoleEntity entity = new RoleEntity();
        mapper.update(request, code, entity);
        return response(HttpStatus.CREATED, MessageConstant.Role.CREATED, toResponse(roleRepository.save(entity)));
    }

    public StructureRS list() {
        var roles = roleRepository.findAllByDeletedAtIsNull().stream().map(this::toResponse).toList();
        return response(HttpStatus.OK, MessageConstant.Role.LIST_RETRIEVED, roles);
    }

    public StructureRS get(Long id) {
        return response(toResponse(requireRole(id)));
    }

    @Transactional
    public StructureRS update(Long id, RoleRequest request) {
        RoleEntity entity = requireRole(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (isBuiltInRole(entity.getCode()) && !entity.getCode().equalsIgnoreCase(code)) {
            throw new ConflictException("The code of a built-in role cannot be changed");
        }
        if (roleRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException(MessageConstant.CONFLICT);
        }
        mapper.update(request, code, entity);
        return response(HttpStatus.OK, MessageConstant.Role.UPDATED, toResponse(roleRepository.saveAndFlush(entity)));
    }

    @Transactional
    public StructureRS delete(Long id) {
        RoleEntity entity = requireRole(id);
        if (isBuiltInRole(entity.getCode())) {
            throw new ConflictException("A built-in role cannot be deleted");
        }
        if (userRepository.existsByRoleIdAndDeletedAtIsNull(id)) {
            throw new ConflictException(MessageConstant.Role.IN_USE);
        }
        entity.markDeleted("system");
        roleRepository.save(entity);
        return response(HttpStatus.OK, MessageConstant.Role.DELETED, null);
    }

    @Transactional
    public StructureRS assignPermissions(Long id, List<Long> permissionIds) {
        RoleEntity entity = requireRole(id);
        List<Long> distinctIds = permissionIds.stream().distinct().toList();
        List<PermissionEntity> permissions = permissionRepository.findAllByIdInAndDeletedAtIsNull(distinctIds);
        if (permissions.size() != distinctIds.size()) {
            throw new NotFoundException(MessageConstant.Permission.NOT_FOUND);
        }
        for (PermissionEntity permission : permissions) {
            if (!entity.getPermissions().contains(permission)) {
                entity.getPermissions().add(permission);
            }
        }
        return response(HttpStatus.OK, MessageConstant.Role.PERMISSIONS_ASSIGNED, toResponse(roleRepository.save(entity)));
    }

    @Transactional
    public StructureRS revokePermission(Long id, Long permissionId) {
        RoleEntity entity = requireRole(id);
        entity.getPermissions().removeIf(permission -> permission.getId().equals(permissionId));
        return response(HttpStatus.OK, MessageConstant.Role.PERMISSION_REVOKED, toResponse(roleRepository.save(entity)));
    }

    private RoleEntity requireRole(Long id) {
        return roleRepository.findById(id)
                .filter(role -> !role.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Role.NOT_FOUND));
    }

    private boolean isBuiltInRole(String code) {
        return UserServiceConstant.ADMIN_ROLE_CODE.equalsIgnoreCase(code)
                || UserServiceConstant.DEFAULT_ROLE_CODE.equalsIgnoreCase(code);
    }

    private RoleResponse toResponse(RoleEntity entity) {
        List<PermissionEntity> permissions = entity.getPermissions().stream()
                .filter(permission -> !permission.isDeleted())
                .toList();
        return mapper.toResponse(entity, permissions);
    }
}
