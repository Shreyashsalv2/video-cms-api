package com.shreyash.videocms;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// The admin account comes from configuration (see AuthService), so Spring's default in-memory user is switched off.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@OpenAPIDefinition(
        info = @Info(title = "Video CMS API", version = "1.0",
                description = "Manage videos and categories for a streaming platform: admin CRUD behind JWT, a draft-to-published workflow, and public read endpoints for published videos."),
        servers = @Server(url = "http://localhost:8080", description = "Local (docker compose up)"))
public class VideoCmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(VideoCmsApplication.class, args);
    }
}
