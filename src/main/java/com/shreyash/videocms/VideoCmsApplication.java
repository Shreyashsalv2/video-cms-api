package com.shreyash.videocms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// The admin account comes from configuration (see AuthService), so Spring's default in-memory user is switched off.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class VideoCmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(VideoCmsApplication.class, args);
    }
}
