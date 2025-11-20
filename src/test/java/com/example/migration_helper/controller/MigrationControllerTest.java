package com.example.migration_helper.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;

import com.example.migration_helper.service.MigrationService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = MigrationController.class)
public class MigrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MigrationService migrationService;

    @Test
    void migrateUsers_returnsCount() throws Exception {
        Mockito.when(migrationService.migrateUsersTable()).thenReturn(3);

        mockMvc.perform(post("/migrate/users").contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Migrated rows: 3")));
    }

    @Test
    void migrateUsersOnce_returnsList() throws Exception {
        List<Map<String,Object>> fake = List.of(
            Map.of("id",1,"name","Alice","email","alice@example.com","success",true)
        );
        Mockito.when(migrationService.migrateUsersOnce()).thenReturn(fake);

        mockMvc.perform(post("/migrate/users/once").contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].success").value(true));
    }
}
