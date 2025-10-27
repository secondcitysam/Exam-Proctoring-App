package com.ExamSeure102.files;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    private final Path rootDir;
    private final String publicBaseUrl; // e.g. "/uploads"

    public FileUploadController(
            @Value("${app.upload.dir:uploads}") String uploadDir,
            @Value("${app.upload.public-base:/uploads}") String publicBaseUrl
    ) throws IOException {
        this.rootDir = Path.of(uploadDir).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl;
        Files.createDirectories(this.rootDir);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Empty file"));
        }

        // Generate safe filename
        String original = file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(original);
        String fname = UUID.randomUUID().toString().replace("-", "");
        String savedName = (ext == null || ext.isBlank()) ? fname : (fname + "." + ext.toLowerCase());

        // Save to disk
        Path target = rootDir.resolve(savedName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        // Build relative public path (served by your static resource handler)
        String relative = publicBaseUrl.endsWith("/")
                ? publicBaseUrl + savedName
                : publicBaseUrl + "/" + savedName;

        // Build ABSOLUTE URL with current host/scheme (e.g., http://localhost:8080/uploads/abc.jpg)
        String absoluteUrl = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path(relative.startsWith("/") ? relative : "/" + relative)
                .toUriString();

        return ResponseEntity.ok(Map.of("url", absoluteUrl));
    }
}
