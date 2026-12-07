package com.example.shopping_project.config.reviewconfig;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

// 업로드한 리뷰 사진을 /uploads/reviews/** 주소로 보여주는 설정
@Configuration
public class ReviewImageConfig implements WebMvcConfigurer {

    private final Path uploadDir;

    public ReviewImageConfig(
            @Value("${review.upload-dir:uploads/reviews}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        String location = uploadDir.toUri().toString();

        if (!location.endsWith("/")) {
            location += "/";
        }

        registry.addResourceHandler("/uploads/reviews/**")
                .addResourceLocations(location);
    }
}
