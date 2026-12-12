package pos.com.userservice.service;

import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.ConflictException;
import pos.com.common.exception.httpstatus.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pos.com.userservice.dto.PermissionRequest;
import pos.com.userservice.entity.PermissionEntity;
import pos.com.userservice.mapper.PermissionMapper;
import pos.com.userservice.repository.PermissionRepository;
import pos.com.userservice.repository.RoleRepository;
import pos.com.common.service.BaseService;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class PermissionService extends BaseService {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final PermissionMapper mapper;

    public PermissionService(PermissionRepository permissionRepository, RoleRepository roleRepository,
                             PermissionMapper mapper) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.mapper = mapper;
    }

    @Transactional
    public StructureRS create(PermissionRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (permissionRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException(MessageConstant.CONFLICT);
        }
        PermissionEntity entity = new PermissionEntity();
        mapper.update(request, code, entity);
        return response(HttpStatus.CREATED, MessageConstant.Permission.CREATED,
                mapper.toResponse(permissionRepository.save(entity)));
    }

    public StructureRS list() {
        var permissions = permissionRepository.findAllByDeletedAtIsNull().stream().map(mapper::toResponse).toList();
        return response(HttpStatus.OK, MessageConstant.Permission.LIST_RETRIEVED, permissions);
    }

    @Transactional
    public StructureRS update(Long id, PermissionRequest request) {
        PermissionEntity entity = requirePermission(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (permissionRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException(MessageConstant.CONFLICT);
        }
        mapper.update(request, code, entity);
        return response(HttpStatus.OK, MessageConstant.Permission.UPDATED,
                mapper.toResponse(permissionRepository.saveAndFlush(entity)));
    }

    @Transactional
    public StructureRS delete(Long id) {
        PermissionEntity entity = requirePermission(id);
        if (roleRepository.existsByPermissionsIdAndDeletedAtIsNull(id)) {
            throw new ConflictException(MessageConstant.Permission.IN_USE);
        }
        entity.markDeleted("system");
        permissionRepository.save(entity);
        return response(HttpStatus.OK, MessageConstant.Permission.DELETED, null);
    }

    private PermissionEntity requirePermission(Long id) {
        return permissionRepository.findById(id)
                .filter(permission -> !permission.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Permission.NOT_FOUND));
    }

}
