package com.shreyash.videocms.common;

import com.shreyash.videocms.category.Category;
import com.shreyash.videocms.category.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Adds a few categories on first start so the API is usable straight away (switch off with app.demo-data=false). */
@Component
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataLoader implements CommandLineRunner {

    private final CategoryRepository categories;

    public DemoDataLoader(CategoryRepository categories) {
        this.categories = categories;
    }

    @Override
    public void run(String... args) {
        if (categories.count() == 0) {
            for (String name : new String[]{"Movies", "Series", "Sports", "News", "Kids"}) {
                categories.save(new Category(name));
            }
        }
    }
}
