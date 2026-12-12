package pos.com.userservice.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import pos.com.userservice.dto.UserAddressRequest;
import pos.com.userservice.dto.UserAddressResponse;
import pos.com.userservice.entity.UserAddressEntity;

@Mapper
public interface UserAddressMapper {

    UserAddressResponse toResponse(UserAddressEntity address);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "district")
    @Mapping(target = "commune")
    @Mapping(target = "street")
    @Mapping(target = "village")
    @Mapping(target = "city")
    @Mapping(target = "houseNumber")
    @Mapping(target = "phoneNumber")
    void update(UserAddressRequest request, @MappingTarget UserAddressEntity address);
}
