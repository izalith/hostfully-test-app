package com.hostfully.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hostfully.booking.dto.CreateBookingRequest;
import com.hostfully.booking.dto.UpdateBookingRequest;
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

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingControllerIntegrationTest {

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
    @WithMockUser(username = "user", roles = "USER")
    void createBookingSuccess() throws Exception {
        CreateBookingRequest request = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void getBookingSuccess() throws Exception {
        // First create a booking
        CreateBookingRequest request = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        MvcResult result = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String bookingId = objectMapper.readTree(response).get("id").asText();

        // Get the booking
        mockMvc.perform(get("/api/bookings/" + bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(bookingId)))
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void updateBookingSuccess() throws Exception {
        // First create a booking
        CreateBookingRequest createRequest = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        MvcResult result = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String bookingId = objectMapper.readTree(response).get("id").asText();

        // Update the booking
        UpdateBookingRequest updateRequest = UpdateBookingRequest.builder()
                .startDate(LocalDate.now().plusDays(2))
                .endDate(LocalDate.now().plusDays(6))
                .build();

        mockMvc.perform(put("/api/bookings/" + bookingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void cancelBookingSuccess() throws Exception {
        // First create a booking
        CreateBookingRequest request = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        MvcResult result = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String bookingId = objectMapper.readTree(response).get("id").asText();

        // Cancel the booking
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELED")));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void rebookCanceledBookingSuccess() throws Exception {
        // First create and cancel a booking
        CreateBookingRequest createRequest = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        MvcResult result = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String bookingId = objectMapper.readTree(response).get("id").asText();

        // Cancel the booking
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isOk());

        // Rebook with new dates
        UpdateBookingRequest rebookRequest = UpdateBookingRequest.builder()
                .startDate(LocalDate.now().plusDays(10))
                .endDate(LocalDate.now().plusDays(15))
                .build();

        mockMvc.perform(post("/api/bookings/" + bookingId + "/rebook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rebookRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void deleteBookingSuccess() throws Exception {
        // First create a booking
        CreateBookingRequest request = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        MvcResult result = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        String bookingId = objectMapper.readTree(response).get("id").asText();

        // Delete the booking (soft delete)
        mockMvc.perform(delete("/api/bookings/" + bookingId))
                .andExpect(status().isNoContent());

        // Verify deleted booking is not accessible (returns 404)
        mockMvc.perform(get("/api/bookings/" + bookingId))
                .andExpect(status().isNotFound());
    }

    @Test
    void accessWithoutAuthenticationShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/bookings/" + NON_EXISTENT_ID))
                .andExpect(status().isUnauthorized());
    }
}
