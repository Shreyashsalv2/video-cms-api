package com.shreyash.videocms.category;

import com.shreyash.videocms.common.BadRequestException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class CategoryController {

    public record CategoryRequest(@NotBlank @Size(max = 80) String name) {}
    public record CategoryResponse(Long id, String name) {
        static CategoryResponse from(Category c) { return new CategoryResponse(c.getId(), c.getName()); }
    }

    private final CategoryRepository categories;

    public CategoryController(CategoryRepository categories) {
        this.categories = categories;
    }

    @GetMapping("/api/categories")
    public List<CategoryResponse> list() {
        return categories.findAll().stream().map(CategoryResponse::from).toList();
    }

    @PostMapping("/api/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        if (categories.existsByNameIgnoreCase(request.name().trim())) {
            throw new BadRequestException("Category '" + request.name().trim() + "' already exists");
        }
        return CategoryResponse.from(categories.save(new Category(request.name().trim())));
    }
}
