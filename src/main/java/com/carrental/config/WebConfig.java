package com.carrental.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:uploads}")
    private String uploadDirectory;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        String uploadLocation = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        if (!uploadLocation.endsWith("/")) {
            uploadLocation += "/";
        }

        // Car images
        registry.addResourceHandler("/uploads/cars/**")
                .addResourceLocations(uploadLocation + "cars/");

        // Customer profile images
        registry.addResourceHandler("/uploads/profiles/**")
                .addResourceLocations(uploadLocation + "profiles/");
    }
}