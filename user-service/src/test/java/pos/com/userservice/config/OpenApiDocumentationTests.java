package pos.com.userservice.config;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pos.com.userservice.controller.AuthController;
import pos.com.userservice.controller.UserController;
import pos.com.userservice.controller.UserProfileImageController;
import pos.com.userservice.security.RestAccessDeniedHandler;
import pos.com.userservice.security.RestAuthenticationEntryPoint;
import pos.com.userservice.security.UserJwtAuthenticationConverter;
import pos.com.userservice.service.AuthTokenService;
import pos.com.userservice.service.UserAddressService;
import pos.com.userservice.service.UserProfileImageService;
import pos.com.userservice.service.UserService;
import pos.com.userservice.service.UserVerificationService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = OpenApiDocumentationTests.WebApplication.class,
        properties = "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
class OpenApiDocumentationTests {

    @Autowired
    private WebApplicationContext webContext;
    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;
    @MockitoBean
    private AuthTokenService authTokenService;
    @MockitoBean
    private UserVerificationService userVerificationService;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private UserAddressService userAddressService;
    @MockitoBean
    private UserProfileImageService userProfileImageService;

    @Test
    void publishesSwaggerAndDocumentsBearerRequirements() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(webContext).addFilters(securityFilterChain).build();

        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("POS User API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/verify-token'].post.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/auth/verify-token'].post.parameters").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].put.requestBody.content['application/json']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].put.requestBody.content['multipart/form-data']").exists())
                .andExpect(jsonPath("$.components.schemas.UpdateUserForm.properties.file.format").value("binary"))
                .andExpect(jsonPath("$.paths['/api/v1/users/files/{fileName}'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/users/files'].post.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].get.parameters").doesNotExist());
        mvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import({OpenApiConfig.class, SecurityConfiguration.class, AuthController.class, UserController.class,
            UserProfileImageController.class,
            UserJwtAuthenticationConverter.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
    static class WebApplication {
    }
}
