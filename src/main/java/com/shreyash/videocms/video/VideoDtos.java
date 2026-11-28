package com.shreyash.videocms.video;

import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;

public final class VideoDtos {
    private VideoDtos() {
    }

    public record VideoRequest(
            @NotBlank @Size(max = 150) String title,
            @Size(max = 2000) String description,
            @Positive Integer durationSeconds,
            @Size(max = 500) @Pattern(regexp = "^https?://.+", message = "must be an http(s) URL") String hlsUrl,
            LocalDate releaseDate,
            @NotNull Long categoryId) {
    }

    public record VideoResponse(Long id, String title, String description, Integer durationSeconds, String hlsUrl,
                                LocalDate releaseDate, VideoStatus status, Long categoryId, String categoryName,
                                Instant createdAt, Instant updatedAt) {
        static VideoResponse from(Video v) {
            return new VideoResponse(v.getId(), v.getTitle(), v.getDescription(), v.getDurationSeconds(), v.getHlsUrl(),
                    v.getReleaseDate(), v.getStatus(), v.getCategory().getId(), v.getCategory().getName(),
                    v.getCreatedAt(), v.getUpdatedAt());
        }
    }
}
