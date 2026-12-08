package com.carrental.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class CarImageStorageService {

    @Value("${app.upload.dir:uploads}")
    private String uploadDirectory;

    private Path getCarImageDirectory() {
        return Path.of(uploadDirectory)
                .toAbsolutePath()
                .normalize()
                .resolve("cars");
    }

    // =====================================
    // STORE CAR IMAGE LOCALLY
    // =====================================

    public String store(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select a car image."
            );
        }

        String contentType = file.getContentType();

        String extension;

        if ("image/jpeg".equalsIgnoreCase(contentType)) {
            extension = ".jpg";
        } else if ("image/png".equalsIgnoreCase(contentType)) {
            extension = ".png";
        } else if ("image/webp".equalsIgnoreCase(contentType)) {
            extension = ".webp";
        } else {
            throw new IllegalArgumentException(
                    "Only JPG, PNG and WEBP images are allowed."
            );
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "Image size must not exceed 5 MB."
            );
        }

        Path directory = getCarImageDirectory();

        Files.createDirectories(directory);

        String fileName = UUID.randomUUID() + extension;

        Path destination = directory.resolve(fileName)
                .normalize();

        if (!destination.startsWith(directory)) {
            throw new IOException("Invalid image file path.");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(
                    inputStream,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }

        return "/uploads/cars/" + fileName;
    }

    // =====================================
    // DELETE OLD LOCAL CAR IMAGE
    // =====================================

    public void delete(String imageUrl) throws IOException {

        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }

        String imagePath = imageUrl;

        // Support existing absolute URLs.
        try {
            java.net.URI uri = java.net.URI.create(imageUrl);

            if (uri.isAbsolute()) {
                imagePath = uri.getPath();
            }
        } catch (IllegalArgumentException ex) {
            return;
        }

        String prefix = "/uploads/cars/";

        // Do not delete external or old Cloudinary images.
        if (imagePath == null || !imagePath.startsWith(prefix)) {
            return;
        }

        String fileName = imagePath.substring(prefix.length());

        // Only allow a single filename, not another directory.
        if (fileName.isBlank()
                || fileName.contains("/")
                || fileName.contains("\\")
                || !fileName.matches(
                    "[a-fA-F0-9-]+\\.(jpg|png|webp)"
                )) {
            return;
        }

        Path directory = getCarImageDirectory();
        Path imageFile = directory.resolve(fileName).normalize();

        if (!imageFile.startsWith(directory)) {
            return;
        }

        Files.deleteIfExists(imageFile);
    }
}