package com.example.migration_helper.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = SourceController.class)
public class SourceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Important: name must match the @Qualifier used in your controller ("sourceJdbc")
    @MockBean(name = "sourceJdbc")
    private JdbcTemplate sourceJdbc;

    @Test
    void addSourceUser_missingEmail_returnsBadRequest() throws Exception {
        String payload = "{ \"name\": \"NoEmail\" }";
        mockMvc.perform(post("/source/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("email is required")));
    }

    @Test
    void addSourceUser_success_returnsOk() throws Exception {
        String payload = "{ \"name\": \"Test\",\"email\":\"t@example.com\" }";
        // JdbcTemplate.update returns int, so stub with thenReturn(...)
        Mockito.when(sourceJdbc.update(Mockito.anyString(), Mockito.any(), Mockito.any())).thenReturn(1);
        mockMvc.perform(post("/source/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Inserted into source")));
    }
}
