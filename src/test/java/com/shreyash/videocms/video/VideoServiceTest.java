package com.shreyash.videocms.video;

import com.shreyash.videocms.category.Category;
import com.shreyash.videocms.category.CategoryRepository;
import com.shreyash.videocms.common.BadRequestException;
import com.shreyash.videocms.common.NotFoundException;
import com.shreyash.videocms.video.VideoDtos.VideoRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VideoServiceTest {

    @Mock
    VideoRepository videos;
    @Mock
    CategoryRepository categories;
    @InjectMocks
    VideoService service;

    Category movies;

    @BeforeEach
    void setUp() {
        movies = new Category("Movies");
    }

    private Video draft(String hls, Integer duration) {
        Video v = new Video();
        v.setId(1L);
        v.setTitle("Trailer");
        v.setHlsUrl(hls);
        v.setDurationSeconds(duration);
        v.setCategory(movies);
        return v;
    }

    @Test
    void createFailsForUnknownCategory() {
        when(categories.findById(99L)).thenReturn(Optional.empty());
        var request = new VideoRequest("Title", null, 60, null, null, 99L);
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(NotFoundException.class);
        verify(videos, never()).save(any());
    }

    @Test
    void createStartsAsDraftAndTrimsTitle() {
        when(categories.findById(1L)).thenReturn(Optional.of(movies));
        when(videos.save(any(Video.class))).thenAnswer(inv -> inv.getArgument(0));
        var created = service.create(new VideoRequest("  Big Match  ", "desc", 5400,
                "https://cdn.example.com/match/master.m3u8", LocalDate.of(2026, 1, 1), 1L));
        assertThat(created.status()).isEqualTo(VideoStatus.DRAFT);
        assertThat(created.title()).isEqualTo("Big Match");
        assertThat(created.categoryName()).isEqualTo("Movies");
    }

    @Test
    void publishNeedsAnHlsPlaylist() {
        when(videos.findById(1L)).thenReturn(Optional.of(draft(null, 120)));
        assertThatThrownBy(() -> service.publish(1L)).isInstanceOf(BadRequestException.class).hasMessageContaining(".m3u8");
    }

    @Test
    void publishRejectsANonHlsUrl() {
        when(videos.findById(1L)).thenReturn(Optional.of(draft("https://cdn.example.com/video.mp4", 120)));
        assertThatThrownBy(() -> service.publish(1L)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void publishNeedsAPositiveDuration() {
        when(videos.findById(1L)).thenReturn(Optional.of(draft("https://cdn.example.com/a.m3u8", null)));
        assertThatThrownBy(() -> service.publish(1L)).isInstanceOf(BadRequestException.class).hasMessageContaining("duration");
    }

    @Test
    void publishMovesDraftToPublishedOnlyOnce() {
        Video v = draft("https://cdn.example.com/a.m3u8", 120);
        when(videos.findById(1L)).thenReturn(Optional.of(v));
        assertThat(service.publish(1L).status()).isEqualTo(VideoStatus.PUBLISHED);
        assertThatThrownBy(() -> service.publish(1L)).isInstanceOf(BadRequestException.class).hasMessageContaining("already");
    }

    @Test
    void editingAPublishedVideoCannotBreakIt() {
        Video v = draft("https://cdn.example.com/a.m3u8", 120);
        v.setStatus(VideoStatus.PUBLISHED);
        when(videos.findById(1L)).thenReturn(Optional.of(v));
        when(categories.findById(1L)).thenReturn(Optional.of(movies));
        var broken = new VideoRequest("Trailer", null, 120, null, null, 1L);
        assertThatThrownBy(() -> service.update(1L, broken)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void draftsAreHiddenFromThePublicEndpoint() {
        when(videos.findByIdAndStatus(1L, VideoStatus.PUBLISHED)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getPublished(1L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deletingAMissingVideoIs404() {
        when(videos.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.delete(5L)).isInstanceOf(NotFoundException.class);
    }
}
