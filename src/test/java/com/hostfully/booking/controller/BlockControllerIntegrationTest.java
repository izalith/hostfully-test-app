package com.hostfully.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hostfully.booking.dto.CreateBlockRequest;
import com.hostfully.booking.dto.CreateBookingRequest;
import com.hostfully.booking.dto.UpdateBlockRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BlockControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final UUID PROPERTY_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");
    private static final UUID NON_EXISTENT_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440999");

    @BeforeEach
    void setUp() {
        // Clean up tables before each test
        jdbcTemplate.execute("DELETE FROM booking");
        jdbcTemplate.execute("DELETE FROM block");
    }

    @Test
    @WithMockUser(username = "Host", roles = {"USER", "HOST"})
    void createBlockSuccess() throws Exception {
        CreateBlockRequest request = CreateBlockRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .reason("Maintenance")
                .build();

        mockMvc.perform(post("/api/blocks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.reason", is("Maintenance")));
    }

    @Test
    @WithMockUser(username = "Host", roles = {"USER", "HOST"})
    void createBlockOverlappingWithBooking() throws Exception {
        // First create a booking
        CreateBookingRequest bookingRequest = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookingRequest)))
                .andExpect(status().isCreated());

        // Try to create a block overlapping with the booking
        CreateBlockRequest blockRequest = CreateBlockRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(3))
                .endDate(LocalDate.now().plusDays(7))
                .reason("Maintenance")
                .build();

        mockMvc.perform(post("/api/blocks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blockRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "Host", roles = {"USER", "HOST"})
    void getBlockSuccess() throws Exception {
        // First create a block
        CreateBlockRequest request = CreateBlockRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .reason("Maintenance")
                .build();

        MvcResult result = mockMvc.perform(post("/api/blocks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String blockId = objectMapper.readTree(response).get("id").asText();

        // Get the block
        mockMvc.perform(get("/api/blocks/" + blockId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(blockId)))
                .andExpect(jsonPath("$.reason", is("Maintenance")));
    }

    @Test
    @WithMockUser(username = "Host", roles = {"USER", "HOST"})
    void updateBlockSuccess() throws Exception {
        // First create a block
        CreateBlockRequest createRequest = CreateBlockRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .reason("Maintenance")
                .build();

        MvcResult result = mockMvc.perform(post("/api/blocks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String blockId = objectMapper.readTree(response).get("id").asText();

        // Update the block
        UpdateBlockRequest updateRequest = UpdateBlockRequest.builder()
                .startDate(LocalDate.now().plusDays(2))
                .endDate(LocalDate.now().plusDays(6))
                .reason("Renovation")
                .build();

        mockMvc.perform(put("/api/blocks/" + blockId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason", is("Renovation")));
    }

    @Test
    @WithMockUser(username = "Host", roles = {"USER", "HOST"})
    void deleteBlockSuccess() throws Exception {
        // First create a block
        CreateBlockRequest request = CreateBlockRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .reason("Maintenance")
                .build();

        MvcResult result = mockMvc.perform(post("/api/blocks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String blockId = objectMapper.readTree(response).get("id").asText();

        // Delete the block (soft delete)
        mockMvc.perform(delete("/api/blocks/" + blockId))
                .andExpect(status().isAccepted());

        // Verify deleted block is not accessible (returns 404)
        mockMvc.perform(get("/api/blocks/" + blockId))
                .andExpect(status().isNotFound());
    }

    @Test
    void accessWithoutAuthenticationShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/blocks/" + NON_EXISTENT_ID))
                .andExpect(status().isUnauthorized());
    }
}
