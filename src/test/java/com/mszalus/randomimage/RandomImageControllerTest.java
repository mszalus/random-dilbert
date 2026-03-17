package com.mszalus.randomimage;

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

class RandomImageControllerTest {

    private ResourceCache cache;
    private RandomImageController controller;

    @BeforeEach
    void setUp() {
        cache = mock(ResourceCache.class);
        controller = new RandomImageController(cache);
    }

    @Test
    void getRandomImage_returnsImageWithDetectedContentType() {
        when(cache.getResources()).thenReturn(List.of(
                new ClassPathResource("dilbert/1989/a.gif")
        ));

        ResponseEntity<Resource> response = controller.getRandomImage();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.IMAGE_GIF, response.getHeaders().getContentType());
    }

    @Test
    void getRandomImage_emptyCache_returns404() {
        when(cache.getResources()).thenReturn(List.of());

        assertEquals(HttpStatus.NOT_FOUND, controller.getRandomImage().getStatusCode());
    }

    @Test
    void getRandomImage_singleImage_alwaysReturnsThatImage() {
        Resource onlyImage = new ClassPathResource("dilbert/1989/a.gif");
        when(cache.getResources()).thenReturn(List.of(onlyImage));

        for (int i = 0; i < 10; i++) {
            assertSame(onlyImage, controller.getRandomImage().getBody());
        }
    }

    @Test
    void getRandomImage_includesCacheControlNoStore() {
        when(cache.getResources()).thenReturn(List.of(
                new ClassPathResource("dilbert/1989/a.gif")
        ));

        ResponseEntity<Resource> response = controller.getRandomImage();

        assertEquals("no-store", response.getHeaders().getCacheControl());
    }

    @Test
    void purgeCache_delegatesToCacheAndReturnsCount() throws IOException {
        when(cache.purge()).thenReturn(List.of(
                new ClassPathResource("dilbert/1989/a.gif"),
                new ClassPathResource("dilbert/1990/b.gif")
        ));

        ResponseEntity<Map<String, Object>> response = controller.purgeCache();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("purged", response.getBody().get("status"));
        assertEquals(2, response.getBody().get("images"));
    }
}
