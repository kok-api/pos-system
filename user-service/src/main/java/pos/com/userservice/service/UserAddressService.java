package pos.com.userservice.service;

import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.ForbiddenException;
import pos.com.common.exception.httpstatus.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pos.com.userservice.dto.UserAddressRequest;
import pos.com.userservice.entity.UserAddressEntity;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.mapper.UserAddressMapper;
import pos.com.userservice.repository.UserAddressRepository;
import pos.com.common.service.BaseService;

@Service
@Transactional(readOnly = true)
public class UserAddressService extends BaseService {

    private final UserAddressRepository userAddressRepository;
    private final UserLookup userLookup;
    private final UserAddressMapper mapper;

    public UserAddressService(UserAddressRepository userAddressRepository, UserLookup userLookup,
                              UserAddressMapper mapper) {
        this.userAddressRepository = userAddressRepository;
        this.userLookup = userLookup;
        this.mapper = mapper;
    }

    @Transactional
    public StructureRS add(Long userId, UserAddressRequest request) {
        UserEntity user = userLookup.requireActive(userId);
        UserAddressEntity entity = new UserAddressEntity();
        entity.setUser(user);
        mapper.update(request, entity);

        UserAddressEntity saved = userAddressRepository.save(entity);
        return response(HttpStatus.CREATED, MessageConstant.UserAddress.CREATED, mapper.toResponse(saved));
    }

    public StructureRS list(Long userId) {
        var addresses = userAddressRepository.findByUserIdAndDeletedAtIsNull(userId).stream()
                .map(mapper::toResponse)
                .toList();
        return response(HttpStatus.OK, MessageConstant.UserAddress.LIST_RETRIEVED, addresses);
    }

    @Transactional
    public StructureRS update(Long userId, Long addressId, UserAddressRequest request) {
        UserAddressEntity entity = requireOwnedAddress(userId, addressId);
        mapper.update(request, entity);
        return response(HttpStatus.OK, MessageConstant.UserAddress.UPDATED,
                mapper.toResponse(userAddressRepository.saveAndFlush(entity)));
    }

    @Transactional
    public StructureRS remove(Long userId, Long addressId) {
        UserAddressEntity entity = requireOwnedAddress(userId, addressId);
        entity.markDeleted("system");
        userAddressRepository.save(entity);
        return response(HttpStatus.OK, MessageConstant.UserAddress.DELETED, null);
    }

    private UserAddressEntity requireOwnedAddress(Long userId, Long addressId) {
        UserAddressEntity entity = userAddressRepository.findById(addressId)
                .filter(address -> !address.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.UserAddress.NOT_FOUND));
        if (!entity.getUser().getId().equals(userId)) {
            throw new ForbiddenException(MessageConstant.UserAddress.NOT_OWNED_BY_USER);
        }
        return entity;
    }

}
