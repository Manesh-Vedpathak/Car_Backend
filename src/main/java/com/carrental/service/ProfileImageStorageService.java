package com.carrental.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

@Service
public class ProfileImageStorageService {

    private final Path uploadDirectory;

    public ProfileImageStorageService(
            @Value("${app.upload.dir:uploads}") String uploadDir
    ) {

        this.uploadDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize()
                .resolve("profiles")
                .normalize();

        try {
            Files.createDirectories(uploadDirectory);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not initialize profile image directory.", e
            );
        }
    }

    // STORE PROFILE IMAGE
    public String store(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select an image."
            );
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "Image size must not exceed 5 MB."
            );
        }

        byte[] imageBytes = file.getBytes();

        String contentType = file.getContentType();

        if (contentType == null ||
                !(contentType.equalsIgnoreCase("image/jpeg") ||
                  contentType.equalsIgnoreCase("image/png"))) {

            throw new IllegalArgumentException(
                    "Only JPG and PNG images are supported."
            );
        }

        // Validate actual image format.
        String format;

        try (
            ByteArrayInputStream input =
                    new ByteArrayInputStream(imageBytes);

            ImageInputStream imageInput =
                    ImageIO.createImageInputStream(input)
        ) {

            if (imageInput == null) {
                throw new IllegalArgumentException(
                        "Invalid image file."
                );
            }

            Iterator<ImageReader> readers =
                    ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                        "Invalid or unsupported image."
                );
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(imageInput);

                format = reader.getFormatName();

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0 ||
                        (long) width * height > 40000000L) {

                    throw new IllegalArgumentException(
                            "Invalid image dimensions."
                    );
                }

            } finally {
                reader.dispose();
            }
        }

        if (!format.equalsIgnoreCase("JPEG") &&
                !format.equalsIgnoreCase("JPG") &&
                !format.equalsIgnoreCase("PNG")) {

            throw new IllegalArgumentException(
                    "Only JPG and PNG images are supported."
            );
        }

        // Decode image to verify that it is readable.
        BufferedImage decoded;

        try (ByteArrayInputStream input =
                     new ByteArrayInputStream(imageBytes)) {

            decoded = ImageIO.read(input);
        }

        if (decoded == null) {
            throw new IllegalArgumentException(
                    "Unable to read image."
            );
        }

        String extension =
                format.equalsIgnoreCase("PNG") ? ".png" : ".jpg";

        String filename = UUID.randomUUID() + extension;

        Path destination = uploadDirectory
                .resolve(filename)
                .normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException(
                    "Invalid image path."
            );
        }

        Files.copy(
                new ByteArrayInputStream(imageBytes),
                destination,
                StandardCopyOption.REPLACE_EXISTING
        );

        return "/uploads/profiles/" + filename;
    }

    // DELETE PROFILE IMAGE
    public void delete(String photoUrl) {

        if (photoUrl == null ||
                !photoUrl.startsWith("/uploads/profiles/")) {
            return;
        }

        String filename = photoUrl.substring(
                "/uploads/profiles/".length()
        );

        if (filename.isBlank() ||
                filename.contains("/") ||
                filename.contains("\\") ||
                filename.contains("..")) {
            return;
        }

        try {

            Path target = uploadDirectory
                    .resolve(filename)
                    .normalize();

            if (target.startsWith(uploadDirectory)) {
                Files.deleteIfExists(target);
            }

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Could not delete old profile image.", e
            );
        }
    }
}