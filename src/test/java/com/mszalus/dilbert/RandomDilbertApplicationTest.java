package com.mszalus.dilbert;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RandomDilbertApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void randomDilbertLocal_returns200WithGif() throws Exception {
        mockMvc.perform(get("/random-dilbert-local"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_GIF));
    }

    @Test
    void index_returns200() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }

    @Test
    void index_containsTitleAndButton() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(content().string(containsString("Random Dilbert")))
                .andExpect(content().string(containsString("Load 5 Random Comics")));
    }

    @Test
    void index_containsGalleryAndApiEndpoint() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(content().string(containsString("id=\"gallery\"")))
                .andExpect(content().string(containsString("/random-dilbert-local")));
    }

    @Test
    void cachePurge_returns200WithCount() throws Exception {
        mockMvc.perform(post("/cache/purge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("purged"))
                .andExpect(jsonPath("$.images").isNumber());
    }
}
