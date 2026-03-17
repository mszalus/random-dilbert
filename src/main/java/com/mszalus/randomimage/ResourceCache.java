package com.mszalus.randomimage;

import org.springframework.core.io.Resource;

import java.io.IOException;
import java.util.List;

/**
 * Cache for classpath resource scan results.
 * Implementations should persist resolved paths so that expensive scans
 * are only performed once per cache lifetime.
 */
public interface ResourceCache {

    /**
     * Loads resources matching the given classpath pattern.
     * Returns from cache if available, otherwise scans and caches.
     */
    List<Resource> load(String classpathPattern) throws IOException;

    /**
     * Returns the currently loaded resources.
     */
    List<Resource> getResources();

    /**
     * Purges the cache and re-scans the classpath.
     */
    List<Resource> purge(String classpathPattern) throws IOException;
}
