package com.shreyash.videocms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end through HTTP, Spring Security, JPA and a real MySQL (started by docker compose or CI). */
@SpringBootTest
@AutoConfigureMockMvc
class ApiFlowTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    private String token() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("accessToken").asText();
    }

    private long createCategory(String auth, String name) throws Exception {
        String body = mvc.perform(post("/api/admin/categories").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private JsonNode createVideo(String auth, String title, long categoryId, String hls, Integer duration) throws Exception {
        var payload = new java.util.LinkedHashMap<String, Object>();
        payload.put("title", title);
        payload.put("categoryId", categoryId);
        payload.put("description", "test video");
        if (hls != null) payload.put("hlsUrl", hls);
        if (duration != null) payload.put("durationSeconds", duration);
        String body = mvc.perform(post("/api/admin/videos").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(payload)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    @Test
    void adminEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/api/admin/videos")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/videos").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void draftToPublishedFlow() throws Exception {
        String auth = token();
        String tag = UUID.randomUUID().toString().substring(0, 8);
        long cat = createCategory(auth, "Sports " + tag);

        JsonNode noStream = createVideo(auth, "No stream " + tag, cat, null, null);
        mvc.perform(post("/api/admin/videos/" + noStream.get("id").asLong() + "/publish").header("Authorization", auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString(".m3u8")));

        JsonNode v = createVideo(auth, "Final " + tag, cat, "https://cdn.example.com/" + tag + "/master.m3u8", 5400);
        long id = v.get("id").asLong();
        mvc.perform(get("/api/videos/" + id)).andExpect(status().isNotFound());          // still a draft

        mvc.perform(post("/api/admin/videos/" + id + "/publish").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mvc.perform(get("/api/videos/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Final " + tag));
        mvc.perform(get("/api/videos").param("q", tag).param("categoryId", String.valueOf(cat)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[*].title", hasItem("Final " + tag)))
                .andExpect(jsonPath("$.content[*].title", not(hasItem("No stream " + tag))));

        mvc.perform(post("/api/admin/videos/" + id + "/unpublish").header("Authorization", auth)).andExpect(status().isOk());
        mvc.perform(get("/api/videos/" + id)).andExpect(status().isNotFound());

        mvc.perform(delete("/api/admin/videos/" + id).header("Authorization", auth)).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/videos/" + id).header("Authorization", auth)).andExpect(status().isNotFound());
    }

    @Test
    void validationErrorsComeBackPerField() throws Exception {
        String auth = token();
        mvc.perform(post("/api/admin/videos").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"hlsUrl\":\"ftp://nope\",\"durationSeconds\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.hlsUrl").exists())
                .andExpect(jsonPath("$.errors.durationSeconds").exists())
                .andExpect(jsonPath("$.errors.categoryId").exists());
    }

    @Test
    void duplicateCategoryIsRejected() throws Exception {
        String auth = token();
        String name = "News " + UUID.randomUUID().toString().substring(0, 8);
        createCategory(auth, name);
        mvc.perform(post("/api/admin/categories").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name.toUpperCase() + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void paginationIsCapped() throws Exception {
        mvc.perform(get("/api/videos").param("size", "500")).andExpect(status().isOk()).andExpect(jsonPath("$.size").value(50));
    }

    @Test
    void writesTheOpenApiSpecForTheDocsPage() throws Exception {
        String spec = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target", "openapi.json"), spec);
    }
}
