package com.smartfurniture.backend.controller;

import com.smartfurniture.backend.dto.auth.ErrorResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1")
public class ProductImageController {
    private final Path directory;

    public ProductImageController(@Value("${smartfurniture.image-dir:${user.home}/.smartfurniture/product-images}") Path directory) {
        this.directory = directory;
    }

    public record UploadedImage(String url) {}

    @PostMapping(value = "/products/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) throws NoSuchAlgorithmException {
        if (file.getSize() > 5L * 1024 * 1024) {
            return ResponseEntity.status(413).body(new ErrorResponse("IMAGE_SIZE", "Mỗi ảnh tối đa 5 MB."));
        }
        try {
            byte[] bytes = file.getBytes();
            String format;
            java.awt.image.BufferedImage image;
            try (var stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers = ImageIO.getImageReaders(stream);
                if (!readers.hasNext()) return invalid();
                var reader = readers.next();
                try {
                    format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                    if (!format.equals("jpeg") && !format.equals("png")) return invalid();
                    reader.setInput(stream);
                    if ((long) reader.getWidth(0) * reader.getHeight(0) > 25_000_000) {
                        return ResponseEntity.badRequest().body(new ErrorResponse("IMAGE_SIZE",
                                "Ảnh vượt quá 25 triệu điểm ảnh. Hãy giảm kích thước ảnh."));
                    }
                    image = reader.read(0);
                } finally {
                    reader.dispose();
                }
            } catch (IOException | IllegalArgumentException ex) {
                return invalid();
            }

            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            String name = hash + "." + format;
            Files.createDirectories(directory);
            Path target = directory.resolve(name);
            if (!Files.exists(target)) {
                Path temp = Files.createTempFile(directory, "image-", ".tmp");
                try {
                    if (!ImageIO.write(image, format, temp.toFile())) return invalid();
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
            String url = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/api/v1/product-images/").path(name).toUriString();
            return ResponseEntity.ok(new UploadedImage(url));
        } catch (IOException ex) {
            return ResponseEntity.internalServerError().body(new ErrorResponse("IMAGE_STORE", "Máy chủ không lưu được ảnh."));
        }
    }

    private ResponseEntity<ErrorResponse> invalid() {
        return ResponseEntity.badRequest().body(new ErrorResponse("IMAGE_FORMAT", "Hãy chọn ảnh JPG hoặc PNG hợp lệ."));
    }

    @GetMapping("/product-images/{name}")
    public ResponseEntity<FileSystemResource> read(@PathVariable String name) {
        if (!name.matches("[a-f0-9]{64}[.](jpeg|png)")) return ResponseEntity.notFound().build();
        var resource = new FileSystemResource(directory.resolve(name));
        if (!resource.isReadable()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS))
                .contentType(name.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                .body(resource);
    }
}
