package pos.com.userservice.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;
import pos.com.userservice.config.OpenApiConfig;
import pos.com.userservice.security.AuthenticatedUser;
import pos.com.userservice.service.UserProfileImageService;

@RestController
@RequestMapping("/api/v1/users/files")
public class UserProfileImageController extends BaseController {

    private final UserProfileImageService images;

    public UserProfileImageController(UserProfileImageService images) {
        this.images = images;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @PreAuthorize("hasAuthority('UPDATE_OWN_PROFILE')")
    public ResponseEntity<StructureRS> upload(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestPart("file") MultipartFile file
    ) {
        return response(images.upload(user.userId(), file));
    }

    @GetMapping("/{fileName}")
    public ResponseEntity<Resource> get(@PathVariable String fileName) {
        var image = images.get(fileName);
        return ResponseEntity.ok().contentType(image.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(fileName).build().toString())
                .cacheControl(CacheControl.noStore()).body(image.content());
    }
}
