package com.carrental.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class CarImageStorageService {

    private final Cloudinary cloudinary;

    public CarImageStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    // Uploaded image details
    public record StoredImage(
        String url,
        String publicId
    ) {}

    // =====================================
    // UPLOAD IMAGE TO CLOUDINARY
    // =====================================

    public StoredImage store(MultipartFile file)
            throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                "Please select a car image."
            );
        }

        String contentType = file.getContentType();

        Set<String> allowedTypes = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
        );

        if (contentType == null ||
                !allowedTypes.contains(contentType)) {

            throw new IllegalArgumentException(
                "Only JPG, PNG and WEBP images are allowed."
            );
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException(
                "Image size must not exceed 5 MB."
            );
        }

        String uniqueName =
            "car-" + UUID.randomUUID();

        Map<?, ?> result = cloudinary.uploader().upload(
            file.getBytes(),

            ObjectUtils.asMap(
                "folder", "velora/cars",
                "public_id", uniqueName,
                "resource_type", "image",
                "overwrite", false
            )
        );

        String secureUrl =
            (String) result.get("secure_url");

        String publicId =
            (String) result.get("public_id");

        if (secureUrl == null || publicId == null) {
            throw new IOException(
                "Cloudinary did not return image details."
            );
        }

        return new StoredImage(
            secureUrl,
            publicId
        );
    }

    // =====================================
    // DELETE IMAGE FROM CLOUDINARY
    // =====================================

    public void delete(String publicId)
            throws IOException {

        if (publicId == null || publicId.isBlank()) {
            return;
        }

        Map<?, ?> result = cloudinary.uploader().destroy(
            publicId,

            ObjectUtils.asMap(
                "resource_type", "image",
                "invalidate", true
            )
        );

        String status = String.valueOf(
            result.get("result")
        );

        if (!"ok".equals(status) &&
                !"not found".equals(status)) {

            throw new IOException(
                "Cloudinary image deletion failed: " + status
            );
        }
    }
}