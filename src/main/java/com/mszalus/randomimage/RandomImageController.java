package com.mszalus.randomimage;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
public class RandomImageController {

    static final String IMAGE_PATTERN = "classpath:dilbert/**/*.gif";

    private final ResourceCache cache;

    public RandomImageController(ResourceCache cache) {
        this.cache = cache;
    }

    @PostConstruct
    public void loadImages() throws IOException {
        cache.load(IMAGE_PATTERN);
    }

    @GetMapping("/random-image")
    public ResponseEntity<Resource> getRandomImage() {
        List<Resource> images = cache.getResources();
        if (images.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Resource image = images.get(ThreadLocalRandom.current().nextInt(images.size()));
        String filename = image.getFilename() != null ? image.getFilename() : "";
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_GIF)
                .header("X-Filename", filename)
                .body(image);
    }

    @PostMapping("/cache/purge")
    public ResponseEntity<Map<String, Object>> purgeCache() throws IOException {
        List<Resource> images = cache.purge(IMAGE_PATTERN);
        return ResponseEntity.ok(Map.of("status", "purged", "images", images.size()));
    }
}
