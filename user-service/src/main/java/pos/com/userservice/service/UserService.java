package pos.com.userservice.service;

import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pos.com.userservice.dto.ChangePasswordRequest;
import pos.com.userservice.dto.SetRoleRequest;
import pos.com.userservice.dto.UpdateUserRequest;
import pos.com.userservice.entity.RoleEntity;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.mapper.UserMapper;
import pos.com.userservice.repository.RoleRepository;
import pos.com.userservice.repository.UserRepository;
import pos.com.common.service.BaseService;

@Service
@Transactional(readOnly = true)
public class UserService extends BaseService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRevoker refreshTokenRevoker;
    private final UserLookup userLookup;
    private final UserMapper mapper;
    private final UserProfileImageService images;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenRevoker refreshTokenRevoker,
            UserLookup userLookup,
            UserMapper mapper,
            UserProfileImageService images
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenRevoker = refreshTokenRevoker;
        this.userLookup = userLookup;
        this.mapper = mapper;
        this.images = images;
    }

    public StructureRS get(Long id) {
        return response(HttpStatus.OK, MessageConstant.User.RETRIEVED, mapper.toResponse(userLookup.requireActive(id)));
    }

    @Transactional
    public StructureRS update(Long id, UpdateUserRequest request) {
        UserEntity entity = userLookup.requireActiveForUpdate(id);
        Long imageId = request.fileMediaId();
        if (imageId != null) {
            var image = images.findOwnedImage(id, imageId);
            if (image.isPresent()) {
                entity.setProfileImage(image.get());
                entity.setFileMediaId(null);
            } else if (entity.getProfileImage() != null || !imageId.equals(entity.getFileMediaId())) {
                throw new NotFoundException("Image not found");
            }
        }
        mapper.update(request, entity);
        return response(HttpStatus.OK, MessageConstant.User.UPDATED, mapper.toResponse(userRepository.saveAndFlush(entity)));
    }

    @Transactional
    public StructureRS updateMultipart(Long id, UpdateUserRequest request, MultipartFile file) {
        UserEntity entity = userLookup.requireActiveForUpdate(id);
        if (file != null && !file.isEmpty()) {
            entity.setProfileImage(images.store(id, file));
            entity.setFileMediaId(null);
        }
        mapper.updateMultipart(request, entity);
        return response(HttpStatus.OK, MessageConstant.User.UPDATED, mapper.toResponse(userRepository.saveAndFlush(entity)));
    }

    @Transactional
    public StructureRS changePassword(Long id, ChangePasswordRequest request) {
        UserEntity entity = userLookup.requireActive(id);
        if (!passwordEncoder.matches(request.currentPassword(), entity.getPassword())) {
            throw new BadRequestException(MessageConstant.User.CURRENT_PASSWORD_INVALID);
        }
        PasswordLength.requireSupported(request.newPassword());
        entity.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(entity);
        refreshTokenRevoker.revokeAllForUser(id);
        return response(HttpStatus.OK, MessageConstant.User.PASSWORD_UPDATED, null);
    }

    @Transactional
    public StructureRS setRole(Long id, SetRoleRequest request) {
        UserEntity entity = userLookup.requireActive(id);
        RoleEntity role = roleRepository.findById(request.roleId())
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Role.NOT_FOUND));
        entity.setRole(role);
        return response(HttpStatus.OK, MessageConstant.User.ROLE_ASSIGNED,
                mapper.toResponse(userRepository.saveAndFlush(entity)));
    }

    @Transactional
    public StructureRS softDelete(Long id) {
        UserEntity entity = userLookup.requireActive(id);
        entity.markDeleted("system");
        userRepository.save(entity);
        refreshTokenRevoker.revokeAllForUser(id);
        return response(HttpStatus.OK, MessageConstant.User.DELETED, null);
    }

}
