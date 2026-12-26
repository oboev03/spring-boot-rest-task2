package com.example.task1;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HousingTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private long exercise(String path, String json, String field, String updated) throws Exception {
        String url = "/api/" + path;
        var response = mvc.perform(post(url).contentType("application/json").content(json))
            .andExpect(status().isCreated()).andReturn().getResponse();
        var item = mapper.readTree(response.getContentAsByteArray());
        long id = item.get("id").asLong();
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mvc.perform(get(url + "/" + id)).andExpect(status().isOk()).andExpect(content().json(json));
        var result = mvc.perform(patch(url + "/" + id).contentType("application/json")
                .content(mapper.writeValueAsString(java.util.Map.of(field, updated))))
            .andExpect(status().isOk()).andExpect(jsonPath("$." + field).value(updated));
        if (path.equals("housing-applications") || path.equals("room-transfer-requests"))
            result.andExpect(jsonPath("$.submittedAt").value(item.get("submittedAt").asText()));
        return id;
    }

    @Test
    void lifecycle() throws Exception {
        long user = exercise("users", "{\"name\":\"Alex\"}", "name", "Alexander");
        long room = exercise("rooms", "{\"number\":\"101\",\"capacity\":2,\"available\":true}", "number", "102");
        long target = exercise("rooms", "{\"number\":\"201\",\"capacity\":2,\"available\":true}", "number", "202");
        long app = exercise("housing-applications", """
            {"userId":%d,"status":"NEW"}
            """.formatted(user), "status", "APPROVED");
        long contract = exercise("residence-contracts", """
            {"applicationId":%d,"roomId":%d,"checkIn":"2026-09-01","checkOut":"2027-07-01","status":"NEW"}
            """.formatted(app, room), "status", "ACTIVE");
        long transfer = exercise("room-transfer-requests", """
            {"contractId":%d,"targetRoomId":%d,"status":"NEW"}
            """.formatted(contract, target), "status", "PENDING");
        String[] parents = {"residence-contracts/" + contract, "housing-applications/" + app,
                            "users/" + user, "rooms/" + room, "rooms/" + target};
        for (String parent : parents)
            mvc.perform(delete("/api/" + parent)).andExpect(status().isConflict());
        mvc.perform(delete("/api/room-transfer-requests/" + transfer)).andExpect(status().isNoContent());
        for (String parent : parents) {
            mvc.perform(delete("/api/" + parent)).andExpect(status().isNoContent());
            mvc.perform(get("/api/" + parent)).andExpect(status().isNotFound());
        }
    }

    @Test
    void invalidInput() throws Exception {
        mvc.perform(post("/api/housing-applications").contentType("application/json")
            .content("{\"submittedAt\":\"2026-01-01\",\"userId\":999,\"status\":\"NEW\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/rooms").contentType("application/json")
            .content("{\"number\":\"1\",\"capacity\":0,\"available\":true}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/housing-applications").contentType("application/json")
            .content("{\"userId\":999,\"status\":\"NEW\"}")).andExpect(status().isNotFound());
    }
}
