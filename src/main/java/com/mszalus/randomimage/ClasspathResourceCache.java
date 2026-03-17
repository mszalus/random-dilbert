package com.mszalus.randomimage;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * File-backed cache for classpath resource scans.
 * Stores resolved resource URLs in a plain-text file (one per line)
 * so that expensive classpath scanning is only performed once.
 */
@Component
public class ClasspathResourceCache implements ResourceCache {

    private static final Logger log = LoggerFactory.getLogger(ClasspathResourceCache.class);

    private final ResourcePatternResolver resolver;
    private final Path cachePath;
    private final String pattern;
    private volatile List<Resource> resources = List.of();

    public ClasspathResourceCache(
            ResourcePatternResolver resolver,
            @Value("${resource.cache.path:${user.home}/.app-cache/resource-cache.txt}") String cacheFilePath,
            @Value("${resource.pattern:classpath:images/**/*}") String pattern) {
        this.resolver = resolver;
        this.cachePath = Path.of(cacheFilePath);
        this.pattern = pattern;
    }

    @PostConstruct
    void init() throws IOException {
        load();
    }

    private void load() throws IOException {
        List<Resource> fromCache = readCache();
        if (!fromCache.isEmpty()) {
            resources = fromCache;
            log.info("Loaded {} resources from cache '{}'", resources.size(), cachePath);
            return;
        }

        resources = scan();
        if (resources.isEmpty()) {
            log.warn("No resources found for pattern '{}'", pattern);
        } else {
            writeCache(resources);
            log.info("Scanned and cached {} resources for pattern '{}'", resources.size(), pattern);
        }
    }

    @Override
    public List<Resource> getResources() {
        return resources;
    }

    @Override
    public List<Resource> purge() throws IOException {
        Files.deleteIfExists(cachePath);
        resources = scan();
        writeCache(resources);
        log.info("Cache purged, re-scanned {} resources", resources.size());
        return resources;
    }

    List<Resource> scan() throws IOException {
        return Arrays.stream(resolver.getResources(pattern)).toList();
    }

    private List<Resource> readCache() {
        try {
            return Files.readAllLines(cachePath).stream()
                    .filter(line -> !line.isBlank())
                    .map(this::toUrlResource)
                    .filter(Objects::nonNull)
                    .toList();
        } catch (NoSuchFileException e) {
            return List.of();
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
                    .filter(Objects::nonNull)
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
            log.warn("Failed to resolve URL for resource {}", resource, e);
            return null;
        }
    }

    private Resource toUrlResource(String url) {
        try {
            return new UrlResource(url);
        } catch (Exception e) {
            log.warn("Failed to create resource from URL '{}'", url, e);
            return null;
        }
    }
}
