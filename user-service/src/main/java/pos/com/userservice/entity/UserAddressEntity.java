package pos.com.userservice.entity;

import pos.com.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "user_address")
public class UserAddressEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "district", length = 100)
    private String district;

    @Column(name = "commune", length = 100)
    private String commune;

    @Column(name = "street", length = 150)
    private String street;

    @Column(name = "village", length = 100)
    private String village;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "house_number", length = 50)
    private String houseNumber;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;
}
