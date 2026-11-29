package pos.com.catalogservice.controller;


import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.service.FileMediaService;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;


@RestController
@RequestMapping("/api/v1/files")
public class FileMediaController extends BaseController {

    private final FileMediaService fileMediaService;

    public FileMediaController(FileMediaService fileMediaService) {
        this.fileMediaService = fileMediaService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> upload(@RequestPart("file") MultipartFile file) {
        return response(fileMediaService.upload(file));
    }

    @GetMapping("/{fileName:.+}")
    public ResponseEntity<Resource> get(@PathVariable String fileName) {
        return ResponseEntity.ok()
                .contentType(fileMediaService.contentType(fileName))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
                .body(fileMediaService.get(fileName));
    }
}
