package pos.com.userservice.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.entity.RoleEntity;
import pos.com.userservice.repository.RoleRepository;

import java.util.Map;

/**
 * Ensures the roles referenced by application code (registration's default role
 * and admin-only endpoints) exist after Flyway has created the role tables.
 */
@Component
public class DefaultRoleSeeder implements ApplicationRunner {

    private static final Map<String, String> DEFAULT_ROLES = Map.of(
            UserServiceConstant.ADMIN_ROLE_CODE, "Administrator",
            UserServiceConstant.DEFAULT_ROLE_CODE, "User"
    );

    private final RoleRepository roleRepository;

    public DefaultRoleSeeder(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (Map.Entry<String, String> role : DEFAULT_ROLES.entrySet()) {
            if (roleRepository.existsByCodeIgnoreCase(role.getKey())) {
                continue;
            }
            RoleEntity entity = new RoleEntity();
            entity.setCode(role.getKey());
            entity.setName(role.getValue());
            roleRepository.save(entity);
        }
    }
}
