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

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "devices")
public class DeviceEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "platform", nullable = false, length = 50)
    private String platform;

    @Column(name = "model", nullable = false, length = 100)
    private String model;

    @Column(name = "push_token", nullable = false, length = 500)
    private String pushToken;

    @Column(name = "last_seen", nullable = false)
    private LocalDateTime lastSeen;
}
