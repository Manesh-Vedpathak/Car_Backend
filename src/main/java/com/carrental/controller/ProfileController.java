package com.carrental.controller;

import com.carrental.model.User;
import com.carrental.repository.UserRepository;
import com.carrental.service.CurrentUserService;
import com.carrental.service.ProfileImageStorageService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final CurrentUserService current;
    private final UserRepository users;
    private final ProfileImageStorageService imageStorage;

    public ProfileController(
            CurrentUserService current,
            UserRepository users,
            ProfileImageStorageService imageStorage
    ) {
        this.current = current;
        this.users = users;
        this.imageStorage = imageStorage;
    }

    // GET CUSTOMER PROFILE
    @GetMapping
    public Map<String, Object> get() {
        return view(current.get());
    }

    // UPDATE CUSTOMER INFORMATION
    @PutMapping
    public Map<String, Object> update(
            @RequestBody Map<String, Object> p
    ) {

        User user = current.get();

        if (p.containsKey("name")) {
            user.setName((String) p.get("name"));
        }

        if (p.containsKey("mobile")) {
            user.setMobile((String) p.get("mobile"));
        }

        if (p.containsKey("gender")) {
            user.setGender((String) p.get("gender"));
        }

        if (p.containsKey("age")) {
            Object age = p.get("age");

            user.setAge(
                age == null || age.toString().isBlank()
                    ? null
                    : Integer.valueOf(age.toString())
            );
        }

        if (p.containsKey("address")) {
            user.setAddress((String) p.get("address"));
        }

        // photoUrl is managed only by the image upload endpoint.

        return view(users.save(user));
    }

    // UPLOAD CROPPED PROFILE PHOTO
    @PostMapping(
        value = "/photo",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public Map<String, Object> uploadPhoto(
            @RequestParam("file") MultipartFile file
    ) {

        User user = current.get();

        String oldPhoto = user.getPhotoUrl();

        try {

            String newPhoto = imageStorage.store(file);

            user.setPhotoUrl(newPhoto);

            User savedUser = users.save(user);

            // Remove the old image after the database update succeeds.
            if (oldPhoto != null && !oldPhoto.equals(newPhoto)) {
                imageStorage.delete(oldPhoto);
            }

            return view(savedUser);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                e.getMessage()
            );

        } catch (IOException e) {

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to save profile photo."
            );
        }
    }

    // REMOVE PROFILE PHOTO
    @DeleteMapping("/photo")
    public Map<String, Object> removePhoto() {

        User user = current.get();

        String oldPhoto = user.getPhotoUrl();

        user.setPhotoUrl(null);

        User savedUser = users.save(user);

        if (oldPhoto != null) {
            imageStorage.delete(oldPhoto);
        }

        return view(savedUser);
    }

    // PROFILE RESPONSE
    private Map<String, Object> view(User user) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("id", user.getId());
        data.put("name", user.getName());
        data.put("email", user.getEmail());
        data.put("mobile", user.getMobile());
        data.put("gender", user.getGender());
        data.put("age", user.getAge());
        data.put("address", user.getAddress());
        data.put("photoUrl", user.getPhotoUrl());

        return data;
    }
}