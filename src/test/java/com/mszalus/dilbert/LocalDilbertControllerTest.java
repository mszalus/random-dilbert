package com.mszalus.dilbert;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalDilbertControllerTest {

    private ResourceCache cache;
    private LocalDilbertController controller;

    @BeforeEach
    void setUp() {
        cache = mock(ResourceCache.class);
        controller = new LocalDilbertController(cache);
    }

    @Test
    void loadImages_delegatesToCache() throws IOException {
        controller.loadImages();

        verify(cache).load(LocalDilbertController.IMAGE_PATTERN);
    }

    @Test
    void getRandomLocalDilbert_returnsImageWithGifContentType() {
        when(cache.getResources()).thenReturn(List.of(
                new ClassPathResource("dilbert/1989/a.gif")
        ));

        ResponseEntity<Resource> response = controller.getRandomLocalDilbert();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.IMAGE_GIF, response.getHeaders().getContentType());
    }

    @Test
    void getRandomLocalDilbert_emptyCache_returns404() {
        when(cache.getResources()).thenReturn(List.of());

        assertEquals(HttpStatus.NOT_FOUND, controller.getRandomLocalDilbert().getStatusCode());
    }

    @Test
    void getRandomLocalDilbert_singleImage_alwaysReturnsThatImage() {
        Resource onlyImage = new ClassPathResource("dilbert/1989/a.gif");
        when(cache.getResources()).thenReturn(List.of(onlyImage));

        for (int i = 0; i < 10; i++) {
            assertSame(onlyImage, controller.getRandomLocalDilbert().getBody());
        }
    }

    @Test
    void purgeCache_delegatesToCacheAndReturnsCount() throws IOException {
        when(cache.purge(LocalDilbertController.IMAGE_PATTERN)).thenReturn(List.of(
                new ClassPathResource("dilbert/1989/a.gif"),
                new ClassPathResource("dilbert/1990/b.gif")
        ));

        ResponseEntity<Map<String, Object>> response = controller.purgeCache();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("purged", response.getBody().get("status"));
        assertEquals(2, response.getBody().get("images"));
    }
}
