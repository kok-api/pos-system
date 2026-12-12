package pos.com.userservice.service;

import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.ForbiddenException;
import pos.com.common.exception.httpstatus.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pos.com.userservice.dto.DeviceRequest;
import pos.com.userservice.entity.DeviceEntity;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.mapper.DeviceMapper;
import pos.com.userservice.repository.DeviceRepository;
import pos.com.common.service.BaseService;

import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class DeviceService extends BaseService {

    private final DeviceRepository deviceRepository;
    private final UserLookup userLookup;
    private final DeviceMapper mapper;

    public DeviceService(DeviceRepository deviceRepository, UserLookup userLookup, DeviceMapper mapper) {
        this.deviceRepository = deviceRepository;
        this.userLookup = userLookup;
        this.mapper = mapper;
    }

    @Transactional
    public StructureRS registerOrUpdate(Long userId, DeviceRequest request) {
        UserEntity user = userLookup.requireActiveForUpdate(userId);
        DeviceEntity entity = deviceRepository
                .findFirstByUserIdAndPushTokenAndDeletedAtIsNullOrderByIdDesc(userId, request.pushToken())
                .orElseGet(() -> {
                    DeviceEntity created = new DeviceEntity();
                    created.setUser(user);
                    return created;
                });
        mapper.update(request, entity);
        entity.setLastSeen(LocalDateTime.now());

        return response(HttpStatus.OK, MessageConstant.Device.REGISTERED, mapper.toResponse(deviceRepository.save(entity)));
    }

    public StructureRS list(Long userId) {
        var devices = deviceRepository.findByUserIdAndDeletedAtIsNull(userId).stream()
                .map(mapper::toResponse)
                .toList();
        return response(HttpStatus.OK, MessageConstant.Device.LIST_RETRIEVED, devices);
    }

    @Transactional
    public StructureRS unregister(Long userId, Long deviceId) {
        DeviceEntity entity = deviceRepository.findById(deviceId)
                .filter(device -> !device.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Device.NOT_FOUND));
        if (!entity.getUser().getId().equals(userId)) {
            throw new ForbiddenException(MessageConstant.Device.NOT_FOUND);
        }
        entity.markDeleted("system");
        deviceRepository.save(entity);
        return response(HttpStatus.OK, MessageConstant.Device.UNREGISTERED, null);
    }

}
