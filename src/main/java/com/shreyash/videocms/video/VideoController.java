package com.shreyash.videocms.video;

import com.shreyash.videocms.common.PageResponse;
import com.shreyash.videocms.video.VideoDtos.VideoRequest;
import com.shreyash.videocms.video.VideoDtos.VideoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class VideoController {

    private static final int MAX_PAGE_SIZE = 50;
    private final VideoService service;

    public VideoController(VideoService service) {
        this.service = service;
    }

    // ---- public: only published videos ----

    @GetMapping("/api/videos")
    @Operation(summary = "List published videos (search by title, filter by category, paginated)")
    public PageResponse<VideoResponse> listPublished(@RequestParam(required = false) String q,
                                                     @RequestParam(required = false) Long categoryId,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "10") int size) {
        return PageResponse.of(service.search(VideoStatus.PUBLISHED, categoryId, q, pageable(page, size)));
    }

    @GetMapping("/api/videos/{id}")
    @Operation(summary = "Get one published video")
    public VideoResponse getPublished(@PathVariable Long id) {
        return service.getPublished(id);
    }

    // ---- admin: everything, including drafts ----

    @GetMapping("/api/admin/videos")
    @SecurityRequirement(name = "bearer")
    public PageResponse<VideoResponse> listAll(@RequestParam(required = false) VideoStatus status,
                                               @RequestParam(required = false) Long categoryId,
                                               @RequestParam(required = false) String q,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return PageResponse.of(service.search(status, categoryId, q, pageable(page, size)));
    }

    @GetMapping("/api/admin/videos/{id}")
    @SecurityRequirement(name = "bearer")
    public VideoResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/api/admin/videos")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Create a video (starts as a draft)")
    public VideoResponse create(@Valid @RequestBody VideoRequest request) {
        return service.create(request);
    }

    @PutMapping("/api/admin/videos/{id}")
    @SecurityRequirement(name = "bearer")
    public VideoResponse update(@PathVariable Long id, @Valid @RequestBody VideoRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/api/admin/videos/{id}/publish")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Publish a draft (needs an .m3u8 HLS URL and a positive duration)")
    public VideoResponse publish(@PathVariable Long id) {
        return service.publish(id);
    }

    @PostMapping("/api/admin/videos/{id}/unpublish")
    @SecurityRequirement(name = "bearer")
    public VideoResponse unpublish(@PathVariable Long id) {
        return service.unpublish(id);
    }

    @DeleteMapping("/api/admin/videos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearer")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    private static PageRequest pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), Sort.by(Sort.Direction.DESC, "id"));
    }
}
