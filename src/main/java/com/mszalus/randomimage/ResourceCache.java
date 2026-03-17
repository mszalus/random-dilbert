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

    List<Resource> getResources();

    List<Resource> purge() throws IOException;
}
