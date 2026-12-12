package pos.com.userservice;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.ConflictException;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.exception.httpstatus.TemporaryException;
import pos.com.common.exception.httpstatus.UnauthorizedException;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.dto.ChangePasswordRequest;
import pos.com.userservice.dto.DeviceRequest;
import pos.com.userservice.dto.DeviceResponse;
import pos.com.userservice.dto.LoginRequest;
import pos.com.userservice.dto.PermissionRequest;
import pos.com.userservice.dto.PermissionResponse;
import pos.com.userservice.dto.RefreshTokenRequest;
import pos.com.userservice.dto.RegisterRequest;
import pos.com.userservice.dto.RoleRequest;
import pos.com.userservice.dto.RoleResponse;
import pos.com.userservice.dto.TokenResponse;
import pos.com.userservice.dto.UpdateUserRequest;
import pos.com.userservice.dto.UserResponse;
import pos.com.userservice.entity.RefreshTokenEntity;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.repository.RefreshTokenRepository;
import pos.com.userservice.repository.RoleRepository;
import pos.com.userservice.repository.UserRepository;
import pos.com.userservice.repository.UserVerificationRepository;
import pos.com.userservice.service.AuthTokenService;
import pos.com.userservice.service.DeviceService;
import pos.com.userservice.service.PermissionService;
import pos.com.userservice.service.RoleService;
import pos.com.userservice.service.UserService;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "security.jwt.refresh-token-ttl=PT5M")
class UserServiceApplicationTests {

    @Autowired
    private WebApplicationContext webContext;
    @Autowired
    private AuthTokenService authTokenService;
    @Autowired
    private UserVerificationRepository verificationRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DeviceService deviceService;
    @Autowired
    private PermissionService permissionService;
    @Autowired
    private RoleService roleService;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private Flyway flyway;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void registrationRejectsPasswordsOverBcryptByteLimit() throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(UUID.randomUUID() + "@example.test", "é".repeat(37));
        MockMvcBuilders.webAppContextSetup(webContext).build()
                .perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void passwordChangeRejectsPasswordsOverBcryptByteLimit() {
        UserEntity user = new UserEntity();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setPassword(passwordEncoder.encode("old-password"));
        Long id = userRepository.save(user).getId();

        assertThatThrownBy(() -> userService.changePassword(id, new ChangePasswordRequest("old-password", "é".repeat(37))))
                .isInstanceOf(BadRequestException.class);
        assertThat(passwordEncoder.matches("old-password", user.getPassword())).isTrue();
    }

    @Test
    @Transactional
    void builtInRoleCodesAndRowsAreProtected() {
        for (String code : List.of("USER", "ADMIN")) {
            Long id = roleRepository.findByCodeIgnoreCase(code).orElseThrow().getId();
            roleService.update(id, new RoleRequest("Updated display name", code, null));
            assertThatThrownBy(() -> roleService.update(id, new RoleRequest("Updated", "REPLACEMENT", null)))
                    .isInstanceOf(ConflictException.class);
            assertThatThrownBy(() -> roleService.delete(id)).isInstanceOf(ConflictException.class);
        }
    }

    @Test
    void flywayMigratesThroughTheApplicationDatasource() {
        assertThat(flyway.getConfiguration().getDataSource()).isSameAs(dataSource);
        assertThat(flyway.info().applied())
                .anyMatch(migration -> "V2__create_user_service_schema.sql".equals(migration.getScript()));
    }

    @Test
    void rejectedLoginCommitsAnAuditRecord() {
        String email = UUID.randomUUID() + "@example.test";
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("2001:db8::1");

        try {
            assertThatThrownBy(() -> authTokenService.login(new LoginRequest(email, "test-password"), request))
                    .isInstanceOf(UnauthorizedException.class);
            assertThat(jdbcTemplate.queryForMap(
                    "SELECT successful, failure_reason, ip_address FROM login_attempts WHERE email = ?", email))
                    .containsEntry("successful", false)
                    .containsEntry("failure_reason", UserServiceConstant.FailureReason.BAD_CREDENTIALS)
                    .containsEntry("ip_address", "2001:db8::1");
        } finally {
            jdbcTemplate.update("DELETE FROM login_attempts WHERE email = ?", email);
        }
    }

    @Test
    @Transactional
    void passwordChangeAndAccountDeletionRevokeRefreshTokens() {
        UserEntity user = new UserEntity();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setPassword(passwordEncoder.encode("old-password"));
        Long userId = userRepository.save(user).getId();
        RefreshTokenEntity beforePasswordChange = saveRefreshToken(userId);

        userService.changePassword(userId, new ChangePasswordRequest("old-password", "new-password"));
        refreshTokenRepository.flush();
        LocalDateTime firstRevocation = beforePasswordChange.getRevokedAt();
        assertThat(firstRevocation).isNotNull();

        RefreshTokenEntity beforeDeletion = saveRefreshToken(userId);
        userService.softDelete(userId);
        refreshTokenRepository.flush();
        assertThat(beforeDeletion.getRevokedAt()).isNotNull();
        assertThat(beforePasswordChange.getRevokedAt()).isEqualTo(firstRevocation);
    }

    private RefreshTokenEntity saveRefreshToken(Long userId) {
        RefreshTokenEntity token = new RefreshTokenEntity();
        token.setUserId(userId);
        token.setTokenHash(UUID.randomUUID().toString());
        token.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5));
        return refreshTokenRepository.save(token);
    }

    @Test
    @Transactional
    void mapsProfileUpdatesWithoutClearingTheExistingFile() {
        UserEntity user = new UserEntity();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setPassword("unused");
        user.setLastName("Existing");
        user.setFileMediaId(42L);
        Long userId = userRepository.save(user).getId();

        var request = new UpdateUserRequest(" Test ", "  ", null, null, null);
        UserResponse response = (UserResponse) userService.update(userId, request).getData();

        assertThat(response.firstName()).isEqualTo("Test");
        assertThat(response.lastName()).isNull();
        assertThat(response.fileMediaId()).isEqualTo(42L);
        assertThat(response.roleId()).isNull();
        assertThat(response.roleName()).isNull();
        assertThat(response.updatedAt()).isAfterOrEqualTo(response.createdAt());
    }

    @Test
    @Transactional
    void uploadsAndAttachesOwnedProfileImagesThroughJsonAndMultipart() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .addFilters(webContext.getBean("springSecurityFilterChain", Filter.class)).build();
        String token = verifiedUserAuthorization();
        String otherToken = verifiedUserAuthorization();
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=");
        var image = new MockMultipartFile("file", "profile.png", MediaType.IMAGE_PNG_VALUE, png);
        var invalidImage = new MockMultipartFile("file", "profile.png", MediaType.IMAGE_PNG_VALUE, new byte[]{0});

        mvc.perform(multipart("/api/v1/users/files").file(image))
                .andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/v1/users/files").file(invalidImage).header("Authorization", token))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/users/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fileMediaId\":0}"))
                .andExpect(status().isBadRequest());

        var upload = mvc.perform(multipart("/api/v1/users/files").file(image).header("Authorization", token))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = JsonPath.parse(upload).read("$.data.id", Long.class);
        String fileName = JsonPath.read(upload, "$.data.fileName");
        String filePath = JsonPath.read(upload, "$.data.filePath");
        String update = "{\"firstName\":\"Profile\",\"fileMediaId\":" + id + "}";

        mvc.perform(put("/api/v1/users/me").header("Authorization", otherToken)
                        .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/users/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileMediaId").value(id))
                .andExpect(jsonPath("$.data.imagePath").value(filePath));

        mvc.perform(get("/api/v1/users/files/{fileName}", fileName))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\""))
                .andExpect(content().bytes(png));
        mvc.perform(head("/api/v1/users/files/{fileName}", fileName))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_PNG));
        mvc.perform(get("/api/v1/users/files/missing.png"))
                .andExpect(status().isNotFound());

        var updatedProfile = mvc.perform(multipart(HttpMethod.PUT, "/api/v1/users/me").file(image).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileMediaId").isNumber())
                .andExpect(jsonPath("$.data.imagePath").isNotEmpty())
                .andExpect(jsonPath("$.data.firstName").value("Profile"))
                .andReturn().getResponse().getContentAsString();

        userService.softDelete(JsonPath.parse(updatedProfile).read("$.data.id", Long.class));
        mvc.perform(get("/api/v1/users/files/{fileName}", fileName))
                .andExpect(status().isNotFound());
    }

    private String verifiedUserAuthorization() {
        String password = "test-password";
        UserEntity user = new UserEntity();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(roleRepository.findByCodeIgnoreCase("USER").orElseThrow());
        user.setVerifyUser(true);
        userRepository.saveAndFlush(user);
        var login = authTokenService.login(new LoginRequest(user.getEmail(), password), new MockHttpServletRequest());
        return "Bearer " + ((TokenResponse) login.getData()).accessToken();
    }

    @Test
    void invalidRegistrationUsesSharedErrorResponse() throws Exception {
        MockMvcBuilders.webAppContextSetup(webContext).build()
                .perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.data.email").exists());
    }

    @Test
    @Transactional
    void registersVerifiesAndRotatesRefreshToken() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String password = "test-password";
        var registration = authTokenService.register(new RegisterRequest("Test", "User", email, password, null));
        Long userId = (Long) registration.getData();
        String code = verificationRepository.findByUserId(userId).orElseThrow().getVerificationCode();
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly(email);
        assertThat(message.getValue().getText()).contains(code);
        assertThat(registration.getStatus()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(userRepository.findById(userId).orElseThrow().getCreatedAt()).isNotNull();

        var mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        String emailPath = email.toUpperCase(Locale.ROOT);
        mvc.perform(post("/api/v1/auth/verification/{email}/request", emailPath))
                .andExpect(status().isOk());
        var verification = verificationRepository.findByUserId(userId).orElseThrow();
        verification.setExpiryTime(LocalDateTime.now().minusMinutes(1));
        verificationRepository.saveAndFlush(verification);
        mvc.perform(post("/api/v1/auth/verification/{email}/confirm", emailPath)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + verification.getVerificationCode() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Verification code has expired"));
        assertThat(userRepository.findById(userId).orElseThrow().isVerifyUser()).isFalse();

        mvc.perform(post("/api/v1/auth/verification/{email}/resend", emailPath))
                .andExpect(status().isOk());
        var resentVerification = verificationRepository.findByUserId(userId).orElseThrow();
        assertThat(resentVerification.getExpiryTime()).isAfter(LocalDateTime.now());
        String resentCode = resentVerification.getVerificationCode();
        var resendMessages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(3)).send(resendMessages.capture());
        assertThat(resendMessages.getValue().getTo()).containsExactly(email);
        assertThat(resendMessages.getValue().getText()).contains(resentCode);

        mvc.perform(post("/api/v1/auth/verification/{email}/confirm", emailPath)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + resentCode + "\"}"))
                .andExpect(status().isOk());
        var login = authTokenService.login(new LoginRequest(email, password), new MockHttpServletRequest());
        TokenResponse tokens = (TokenResponse) login.getData();
        assertThat(tokens.permissions()).contains("READ_OWN_PROFILE");

        var originalToken = new RefreshTokenRequest(tokens.refreshToken());
        TokenResponse refreshed = (TokenResponse) authTokenService.refresh(originalToken).getData();
        assertThat(refreshed.refreshToken()).isNotEqualTo(tokens.refreshToken());
        assertThatThrownBy(() -> authTokenService.refresh(originalToken)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void mailFailureRollsBackRegistration() {
        String email = UUID.randomUUID() + "@example.test";
        doThrow(new MailSendException("Test delivery failure")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> authTokenService.register(new RegisterRequest(null, null, email, "test-password", null)))
                .isInstanceOf(TemporaryException.class);
        assertThat(userRepository.existsByEmailIgnoreCase(email)).isFalse();
    }

    @Test
    @Transactional
    void registersAnActiveDeviceAgainAfterUnregisteringIt() {
        UserEntity user = new UserEntity();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setPassword("unused");
        Long userId = userRepository.save(user).getId();

        DeviceRequest request = new DeviceRequest("Android", "Test device", "test-push-token");
        DeviceResponse original = (DeviceResponse) deviceService.registerOrUpdate(userId, request).getData();
        deviceService.unregister(userId, original.id());
        DeviceResponse replacement = (DeviceResponse) deviceService.registerOrUpdate(userId, request).getData();
        DeviceResponse updated = (DeviceResponse) deviceService.registerOrUpdate(userId, request).getData();

        assertThat(replacement.id()).isNotEqualTo(original.id());
        assertThat(updated.id()).isEqualTo(replacement.id());
        assertThat(deviceService.list(userId).getData()).isEqualTo(List.of(updated));
    }

    @Test
    @Transactional
    void hidesDeletedRolesAndPermissionsAndRejectsDeletedAssignments() {
        String code = UUID.randomUUID().toString();
        PermissionResponse permission = (PermissionResponse) permissionService
                .create(new PermissionRequest("Test permission", code, null)).getData();
        RoleResponse role = (RoleResponse) roleService.create(new RoleRequest("Test role", code, null)).getData();
        RoleResponse assigned = (RoleResponse) roleService
                .assignPermissions(role.id(), List.of(permission.id(), permission.id())).getData();
        assertThat(assigned.permissions()).containsExactly(permission);

        roleService.revokePermission(role.id(), permission.id());
        permissionService.delete(permission.id());
        roleService.delete(role.id());
        assertThat((List<?>) permissionService.list().getData()).noneMatch(
                result -> ((PermissionResponse) result).id().equals(permission.id()));
        assertThat((List<?>) roleService.list().getData()).noneMatch(
                result -> ((RoleResponse) result).id().equals(role.id()));

        RoleResponse activeRole = (RoleResponse) roleService
                .create(new RoleRequest("Active role", UUID.randomUUID().toString(), null)).getData();
        assertThatThrownBy(() -> roleService.assignPermissions(activeRole.id(), List.of(permission.id())))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @Transactional
    void onlyActiveAssignmentsPreventRoleAndPermissionDeletion() {
        String code = UUID.randomUUID().toString();
        PermissionResponse permission = (PermissionResponse) permissionService
                .create(new PermissionRequest(" Test permission ", code, null)).getData();
        RoleResponse role = (RoleResponse) roleService
                .create(new RoleRequest(" Test role ", code, "Old description")).getData();
        assertThat(permission.name()).isEqualTo("Test permission");
        assertThat(role.name()).isEqualTo("Test role");

        RoleResponse updatedRole = (RoleResponse) roleService
                .update(role.id(), new RoleRequest(" Updated role ", " " + code + " ", null)).getData();
        assertThat(updatedRole.name()).isEqualTo("Updated role");
        assertThat(updatedRole.code()).isEqualToIgnoringCase(code);
        assertThat(updatedRole.description()).isNull();
        roleService.assignPermissions(role.id(), List.of(permission.id()));

        UserEntity user = new UserEntity();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setPassword("unused");
        user.setRole(roleRepository.findById(role.id()).orElseThrow());
        Long userId = userRepository.save(user).getId();

        assertThatThrownBy(() -> roleService.delete(role.id())).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> permissionService.delete(permission.id())).isInstanceOf(ConflictException.class);

        userService.softDelete(userId);
        assertThat(roleService.delete(role.id()).getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(permissionService.delete(permission.id()).getStatus()).isEqualTo(HttpStatus.OK.value());
    }

}
