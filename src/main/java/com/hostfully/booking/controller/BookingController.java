package com.hostfully.booking.controller;

import com.hostfully.booking.dto.BookingResponse;
import com.hostfully.booking.dto.CreateBookingRequest;
import com.hostfully.booking.dto.UpdateBookingRequest;
import com.hostfully.booking.model.Booking;
import com.hostfully.booking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody CreateBookingRequest request) {
        BookingResponse response = toResponse(
                bookingService.createBooking(request, user.getUsername())
        );
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBooking(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id) {
        BookingResponse response = toResponse(
                bookingService.getBooking(id)
        );
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BookingResponse> updateBooking(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBookingRequest request) {
        BookingResponse response = toResponse(
                bookingService.updateBooking(id, request, user.getUsername())
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id) {
        BookingResponse response = toResponse(
                bookingService.cancelBooking(id, user.getUsername())
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/rebook")
    public ResponseEntity<BookingResponse> rebookBooking(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBookingRequest request) {
        Booking response = bookingService.rebookCanceledBooking(id, request, user.getUsername());
        return ResponseEntity.ok(toResponse(response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBooking(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id) {
        bookingService.deleteBooking(id, user.getUsername());
        return ResponseEntity.noContent().build();
    }

    private BookingResponse toResponse(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .propertyId(booking.getPropertyId())
                .startDate(booking.getStartDate())
                .endDate(booking.getEndDate())
                .status(booking.getStatus())
                .createdAt(booking.getCreatedAt())
                .updatedAt(booking.getUpdatedAt())
                .build();
    }
}
