package com.mszalus.randomimage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * File-backed cache for classpath resource scans.
 * Stores resolved resource paths in a plain-text file (one per line)
 * so that expensive classpath scanning is only performed once.
 */
@Component
public class ClasspathResourceCache implements ResourceCache {

    private static final Logger log = LoggerFactory.getLogger(ClasspathResourceCache.class);

    private final ResourcePatternResolver resolver;
    private final Path cachePath;
    private volatile List<Resource> resources = List.of();

    public ClasspathResourceCache(
            ResourcePatternResolver resolver,
            @Value("${resource.cache.path:${user.home}/.app-cache/resource-cache.txt}") String cacheFilePath) {
        this.resolver = resolver;
        this.cachePath = Path.of(cacheFilePath);
    }

    /**
     * Loads resources matching the given classpath pattern.
     * Reads from cache file if available, otherwise scans the classpath and writes the cache.
     */
    public List<Resource> load(String classpathPattern) throws IOException {
        List<Resource> fromCache = readCache();
        if (!fromCache.isEmpty()) {
            resources = fromCache;
            log.info("Loaded {} resources from cache '{}'", resources.size(), cachePath);
            return resources;
        }

        resources = scan(classpathPattern);
        if (resources.isEmpty()) {
            log.warn("No resources found for pattern '{}'", classpathPattern);
        } else {
            writeCache(resources);
            log.info("Scanned and cached {} resources for pattern '{}'", resources.size(), classpathPattern);
        }
        return resources;
    }

    /**
     * Returns the currently loaded resources.
     */
    public List<Resource> getResources() {
        return resources;
    }

    /**
     * Purges the cache file, re-scans the classpath, and writes a fresh cache.
     */
    public List<Resource> purge(String classpathPattern) throws IOException {
        Files.deleteIfExists(cachePath);
        resources = scan(classpathPattern);
        writeCache(resources);
        log.info("Cache purged, re-scanned {} resources", resources.size());
        return resources;
    }

    List<Resource> scan(String classpathPattern) throws IOException {
        return Arrays.stream(resolver.getResources(classpathPattern)).toList();
    }

    private List<Resource> readCache() {
        try {
            if (!Files.exists(cachePath)) {
                return List.of();
            }
            List<Resource> cached = Files.readAllLines(cachePath).stream()
                    .filter(line -> !line.isBlank())
                    .map(this::toUrlResource)
                    .filter(r -> r != null)
                    .toList();
            return cached.isEmpty() ? List.of() : cached;
        } catch (IOException e) {
            log.warn("Failed to read cache file '{}', will re-scan", cachePath, e);
            return List.of();
        }
    }

    private void writeCache(List<Resource> resources) {
        try {
            Files.createDirectories(cachePath.getParent());
            List<String> urls = resources.stream()
                    .map(this::toUrl)
                    .filter(u -> u != null)
                    .toList();
            Files.write(cachePath, urls);
        } catch (IOException e) {
            log.warn("Failed to write cache file '{}'", cachePath, e);
        }
    }

    private String toUrl(Resource resource) {
        try {
            return resource.getURL().toString();
        } catch (IOException e) {
            return null;
        }
    }

    private Resource toUrlResource(String url) {
        try {
            return new UrlResource(url);
        } catch (Exception e) {
            return null;
        }
    }
}
