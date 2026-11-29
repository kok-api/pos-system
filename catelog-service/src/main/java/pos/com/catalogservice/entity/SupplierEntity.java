package pos.com.catalogservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import pos.com.common.entity.BaseEntity;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "suppliers")
public class SupplierEntity extends BaseEntity {

    @Column(name = "supplier_name", nullable = false, length = 200)
    private String name;

    @Column(name = "supplier_name_kh", nullable = false, length = 200)
    private String nameKh;

    @Column(name = "contact_name", length = 100)
    private String contactName;

    @Column(name = "contact_email", length = 150)
    private String email;

    @Column(name = "contact_phone", length = 20)
    private String phone;

    @Column(name = "address", length = 500)
    private String address;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_media_id")
    private FileMediaEntity fileMedia;

    @OneToMany(mappedBy = "supplier")
    private List<ProductEntity> products = new ArrayList<>();

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }
}
