package com.mszalus.randomimage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.support.ResourcePatternResolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ClasspathResourceCacheTest {

    private static final String PATTERN = "classpath:things/**/*.gif";

    @TempDir
    Path tempDir;

    private ResourcePatternResolver resolver;
    private Path cacheFile;

    private Resource res1;
    private Resource res2;
    private Resource res3;

    @BeforeEach
    void setUp() throws IOException {
        resolver = mock(ResourcePatternResolver.class);
        cacheFile = tempDir.resolve("resource-cache.txt");

        Path f1 = tempDir.resolve("a.gif");
        Path f2 = tempDir.resolve("b.gif");
        Path f3 = tempDir.resolve("c.gif");
        Files.write(f1, new byte[]{0});
        Files.write(f2, new byte[]{0});
        Files.write(f3, new byte[]{0});
        res1 = new UrlResource(f1.toUri());
        res2 = new UrlResource(f2.toUri());
        res3 = new UrlResource(f3.toUri());
    }

    private ClasspathResourceCache createCache() {
        return new ClasspathResourceCache(resolver, cacheFile.toString(), PATTERN);
    }

    // --- Scan path ---

    @Test
    void init_scansClasspathWhenNoCacheExists() throws IOException {
        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{res1, res2});

        ClasspathResourceCache cache = createCache();
        cache.init();

        assertEquals(2, cache.getResources().size());
        verify(resolver).getResources(PATTERN);
    }

    @Test
    void init_noResourcesFound_returnsEmptyList() throws IOException {
        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{});

        ClasspathResourceCache cache = createCache();
        cache.init();

        assertTrue(cache.getResources().isEmpty());
    }

    @Test
    void init_resolverThrows_propagatesException() throws IOException {
        when(resolver.getResources(PATTERN)).thenThrow(new IOException("scan failed"));

        ClasspathResourceCache cache = createCache();
        assertThrows(IOException.class, cache::init);
    }

    // --- Cache write ---

    @Test
    void init_writesCacheFileAfterScan() throws IOException {
        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{res1, res2});

        ClasspathResourceCache cache = createCache();
        cache.init();

        assertTrue(Files.exists(cacheFile));
        List<String> lines = Files.readAllLines(cacheFile);
        assertEquals(2, lines.size());
        assertTrue(lines.stream().allMatch(l -> l.startsWith("file:/")));
    }

    // --- Cache read ---

    @Test
    void init_usesCacheWhenPresent_skipsResolver() throws IOException {
        Files.writeString(cacheFile,
                res1.getURL() + "\n" + res2.getURL() + "\n");

        ClasspathResourceCache cache = createCache();
        cache.init();

        verify(resolver, never()).getResources(any());
        assertEquals(2, cache.getResources().size());
    }

    @Test
    void init_emptyCacheFile_fallsBackToScan() throws IOException {
        Files.writeString(cacheFile, "\n");
        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{res1});

        ClasspathResourceCache cache = createCache();
        cache.init();

        verify(resolver).getResources(PATTERN);
        assertEquals(1, cache.getResources().size());
    }

    // --- Cache roundtrip with special characters ---

    @Test
    void init_roundtripsSpecialCharactersCorrectly() throws IOException {
        Path special = tempDir.resolve("boss's file (1).gif");
        Files.write(special, new byte[]{0});
        Resource specialRes = new UrlResource(special.toUri());

        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{specialRes});

        ClasspathResourceCache cache = createCache();
        cache.init();
        assertTrue(Files.exists(cacheFile));

        // Reconstruct from cache
        ClasspathResourceCache freshCache = new ClasspathResourceCache(resolver, cacheFile.toString(), PATTERN);
        freshCache.init();

        assertEquals(1, freshCache.getResources().size());
        assertTrue(freshCache.getResources().get(0).exists());
        verify(resolver, times(1)).getResources(any());
    }

    // --- getResources ---

    @Test
    void getResources_beforeInit_returnsEmptyList() {
        ClasspathResourceCache cache = createCache();
        assertTrue(cache.getResources().isEmpty());
    }

    @Test
    void getResources_afterInit_returnsSameList() throws IOException {
        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{res1});
        ClasspathResourceCache cache = createCache();
        cache.init();

        assertSame(cache.getResources(), cache.getResources());
        assertEquals(1, cache.getResources().size());
    }

    // --- Purge ---

    @Test
    void purge_deletesCacheReScansAndRewrites() throws IOException {
        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{res1});
        ClasspathResourceCache cache = createCache();
        cache.init();
        assertTrue(Files.exists(cacheFile));

        when(resolver.getResources(PATTERN)).thenReturn(new Resource[]{res1, res2, res3});

        List<Resource> result = cache.purge();

        assertEquals(3, result.size());
        assertEquals(3, cache.getResources().size());
        assertEquals(3, Files.readAllLines(cacheFile).size());
    }
}
