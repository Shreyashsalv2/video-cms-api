package com.shreyash.videocms.video;

import com.shreyash.videocms.category.Category;
import com.shreyash.videocms.category.CategoryRepository;
import com.shreyash.videocms.common.BadRequestException;
import com.shreyash.videocms.common.NotFoundException;
import com.shreyash.videocms.video.VideoDtos.VideoRequest;
import com.shreyash.videocms.video.VideoDtos.VideoResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class VideoService {

    private final VideoRepository videos;
    private final CategoryRepository categories;

    public VideoService(VideoRepository videos, CategoryRepository categories) {
        this.videos = videos;
        this.categories = categories;
    }

    public VideoResponse create(VideoRequest request) {
        Video v = new Video();
        apply(v, request);
        return VideoResponse.from(videos.save(v));
    }

    public VideoResponse update(Long id, VideoRequest request) {
        Video v = find(id);
        apply(v, request);
        if (v.getStatus() == VideoStatus.PUBLISHED) {
            checkPublishable(v);          // a published video must stay valid after an edit
        }
        return VideoResponse.from(v);
    }

    public void delete(Long id) {
        videos.delete(find(id));
    }

    /** Draft -> published, only when everything a player needs is present. */
    public VideoResponse publish(Long id) {
        Video v = find(id);
        if (v.getStatus() == VideoStatus.PUBLISHED) {
            throw new BadRequestException("Video " + id + " is already published");
        }
        checkPublishable(v);
        v.setStatus(VideoStatus.PUBLISHED);
        return VideoResponse.from(v);
    }

    public VideoResponse unpublish(Long id) {
        Video v = find(id);
        v.setStatus(VideoStatus.DRAFT);
        return VideoResponse.from(v);
    }

    @Transactional(readOnly = true)
    public VideoResponse get(Long id) {
        return VideoResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public VideoResponse getPublished(Long id) {
        return videos.findByIdAndStatus(id, VideoStatus.PUBLISHED).map(VideoResponse::from)
                .orElseThrow(() -> new NotFoundException("Video " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public Page<VideoResponse> search(VideoStatus status, Long categoryId, String q, Pageable pageable) {
        String query = (q == null || q.isBlank()) ? null : q.trim();
        return videos.search(status, categoryId, query, pageable).map(VideoResponse::from);
    }

    static void checkPublishable(Video v) {
        if (v.getHlsUrl() == null || !v.getHlsUrl().endsWith(".m3u8")) {
            throw new BadRequestException("A published video needs an HLS stream URL ending in .m3u8");
        }
        if (v.getDurationSeconds() == null || v.getDurationSeconds() <= 0) {
            throw new BadRequestException("A published video needs a positive duration");
        }
    }

    private void apply(Video v, VideoRequest r) {
        Category category = categories.findById(r.categoryId())
                .orElseThrow(() -> new NotFoundException("Category " + r.categoryId() + " not found"));
        v.setTitle(r.title().trim());
        v.setDescription(r.description());
        v.setDurationSeconds(r.durationSeconds());
        v.setHlsUrl(r.hlsUrl());
        v.setReleaseDate(r.releaseDate());
        v.setCategory(category);
    }

    private Video find(Long id) {
        return videos.findById(id).orElseThrow(() -> new NotFoundException("Video " + id + " not found"));
    }
}
