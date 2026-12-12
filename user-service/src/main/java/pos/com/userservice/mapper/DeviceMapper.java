package pos.com.userservice.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import pos.com.userservice.dto.DeviceRequest;
import pos.com.userservice.dto.DeviceResponse;
import pos.com.userservice.entity.DeviceEntity;

@Mapper
public interface DeviceMapper {

    DeviceResponse toResponse(DeviceEntity device);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "platform")
    @Mapping(target = "model")
    @Mapping(target = "pushToken")
    void update(DeviceRequest request, @MappingTarget DeviceEntity device);
}
