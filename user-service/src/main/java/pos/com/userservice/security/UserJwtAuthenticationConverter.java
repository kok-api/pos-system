package pos.com.userservice.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import pos.com.userservice.constant.UserServiceConstant;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class UserJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList(UserServiceConstant.Claim.ROLES);
        if (roles == null) {
            roles = List.of();
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<>(roles.stream()
                .filter(role -> role != null && !role.isBlank())
                .map(String::trim)
                .map(role -> role.toUpperCase(Locale.ROOT))
                .map(role -> role.startsWith(UserServiceConstant.ROLE_PREFIX)
                        ? role
                        : UserServiceConstant.ROLE_PREFIX + role)
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .toList());

        List<String> permissions = jwt.getClaimAsStringList(UserServiceConstant.Claim.PERMISSIONS);
        if (permissions != null) {
            permissions.stream()
                    .filter(permission -> permission != null && !permission.isBlank())
                    .map(String::trim)
                    .map(permission -> permission.toUpperCase(Locale.ROOT))
                    .map(SimpleGrantedAuthority::new)
                    .forEach(authorities::add);
        }

        Long userId = Long.valueOf(jwt.getClaimAsString(UserServiceConstant.Claim.USER_ID));
        AuthenticatedUser principal = new AuthenticatedUser(userId, jwt.getSubject(), List.copyOf(roles));
        return new UserJwtAuthenticationToken(jwt, principal, authorities);
    }
}
