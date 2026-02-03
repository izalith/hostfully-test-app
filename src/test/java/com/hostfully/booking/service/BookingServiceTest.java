package com.hostfully.booking.service;

import com.hostfully.booking.dto.CreateBookingRequest;
import com.hostfully.booking.dto.UpdateBookingRequest;
import com.hostfully.booking.exception.AccessRestrictedException;
import com.hostfully.booking.exception.BookingConflictException;
import com.hostfully.booking.exception.InvalidBookingStateException;
import com.hostfully.booking.exception.ResourceNotFoundException;
import com.hostfully.booking.model.Block;
import com.hostfully.booking.model.Booking;
import com.hostfully.booking.model.BookingStatus;
import com.hostfully.booking.repository.BlockRepository;
import com.hostfully.booking.repository.BookingRepository;
import com.hostfully.booking.repository.PropertyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BlockRepository blockRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private BookingService bookingService;

    private CreateBookingRequest createRequest;
    private UpdateBookingRequest updateRequest;
    private Booking activeBooking;
    private Booking canceledBooking;

    private static final UUID PROPERTY_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");
    private static final UUID BOOKING_ID_1 = UUID.fromString("550e8400-e29b-41d4-a716-446655440010");
    private static final UUID BOOKING_ID_2 = UUID.fromString("550e8400-e29b-41d4-a716-446655440020");
    private static final String USER_ID = "testuser";
    private static final String OTHER_USER_ID = "otheruser";

    @BeforeEach
    void setUp() {
        createRequest = CreateBookingRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .build();

        updateRequest = UpdateBookingRequest.builder()
                .startDate(LocalDate.now().plusDays(2))
                .endDate(LocalDate.now().plusDays(6))
                .build();

        activeBooking = Booking.builder()
                .id(BOOKING_ID_1)
                .propertyId(PROPERTY_ID)
                .guest(USER_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .status(BookingStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        canceledBooking = Booking.builder()
                .id(BOOKING_ID_2)
                .propertyId(PROPERTY_ID)
                .guest(USER_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .status(BookingStatus.CANCELED)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createBookingSuccess() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(blockRepository.findOverlappingBlocks(any(UUID.class), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenReturn(activeBooking);

        Booking response = bookingService.createBooking(createRequest, USER_ID);

        assertNotNull(response);
        assertEquals(BOOKING_ID_1, response.getId());
        assertEquals(BookingStatus.ACTIVE, response.getStatus());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void createBookingPropertyNotFound() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> bookingService.createBooking(createRequest, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBookingOverlappingBooking() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), any()))
                .thenReturn(List.of(activeBooking));

        assertThrows(BookingConflictException.class, () -> bookingService.createBooking(createRequest, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBooking_OverlappingBlock() {
        Block block = Block.builder()
                .id(UUID.randomUUID())
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(10))
                .build();

        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(blockRepository.findOverlappingBlocks(any(UUID.class), any(), any(), any()))
                .thenReturn(List.of(block));

        assertThrows(BookingConflictException.class, () -> bookingService.createBooking(createRequest, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBookingInvalidDates() {
        createRequest.setStartDate(LocalDate.now().plusDays(5));
        createRequest.setEndDate(LocalDate.now().plusDays(1));

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(createRequest, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void getBookingSuccess() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));

        Booking response = bookingService.getBooking(BOOKING_ID_1);

        assertNotNull(response);
        assertEquals(BOOKING_ID_1, response.getId());
        assertEquals(BookingStatus.ACTIVE, response.getStatus());
    }

    @Test
    void getBookingNotFound() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> bookingService.getBooking(BOOKING_ID_1));
    }

    @Test
    void getBookingDeletedBookingThrowsNotFoundException() {
        Booking deletedBooking = Booking.builder()
                .id(BOOKING_ID_1)
                .propertyId(PROPERTY_ID)
                .guest(USER_ID)
                .status(BookingStatus.DELETED)
                .build();
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(deletedBooking));

        assertThrows(ResourceNotFoundException.class, () -> bookingService.getBooking(BOOKING_ID_1));
    }

    @Test
    void updateBookingSuccess() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), eq(BOOKING_ID_1)))
                .thenReturn(Collections.emptyList());
        when(blockRepository.findOverlappingBlocks(any(UUID.class), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking response = bookingService.updateBooking(BOOKING_ID_1, updateRequest, USER_ID);

        assertNotNull(response);
        assertEquals(updateRequest.getStartDate(), response.getStartDate());
        assertEquals(updateRequest.getEndDate(), response.getEndDate());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void updateCanceledBooking() {
        when(bookingRepository.findById(BOOKING_ID_2)).thenReturn(Optional.of(canceledBooking));

        assertThrows(InvalidBookingStateException.class, () -> bookingService.updateBooking(BOOKING_ID_2, updateRequest, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void cancelBookingSuccess() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> {
            Booking b = i.getArgument(0);
            b.setStatus(BookingStatus.CANCELED);
            return b;
        });

        Booking response = bookingService.cancelBooking(BOOKING_ID_1, USER_ID);

        assertNotNull(response);
        assertEquals(BookingStatus.CANCELED, response.getStatus());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void cancelBookingAlreadyCanceled() {
        when(bookingRepository.findById(BOOKING_ID_2)).thenReturn(Optional.of(canceledBooking));

        assertThrows(InvalidBookingStateException.class, () -> bookingService.cancelBooking(BOOKING_ID_2, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rebookCanceledBookingSuccess() {
        when(bookingRepository.findById(BOOKING_ID_2)).thenReturn(Optional.of(canceledBooking));
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), eq(BOOKING_ID_2)))
                .thenReturn(Collections.emptyList());
        when(blockRepository.findOverlappingBlocks(any(UUID.class), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> {
            Booking b = i.getArgument(0);
            b.setStatus(BookingStatus.ACTIVE);
            return b;
        });

        Booking response = bookingService.rebookCanceledBooking(BOOKING_ID_2, updateRequest, USER_ID);

        assertNotNull(response);
        assertEquals(BookingStatus.ACTIVE, response.getStatus());
        assertEquals(updateRequest.getStartDate(), response.getStartDate());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void rebookCanceledBookingNotCanceled() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));

        assertThrows(InvalidBookingStateException.class, () -> bookingService.rebookCanceledBooking(BOOKING_ID_1, updateRequest, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void deleteBookingSuccess() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        bookingService.deleteBooking(BOOKING_ID_1, USER_ID);

        verify(bookingRepository).save(argThat(booking -> booking.getStatus() == BookingStatus.DELETED));
    }

    @Test
    void deleteBookingNotFound() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> bookingService.deleteBooking(BOOKING_ID_1, USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void updateBookingAccessDenied() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));

        assertThrows(AccessRestrictedException.class, () -> bookingService.updateBooking(BOOKING_ID_1, updateRequest, OTHER_USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void cancelBookingAccessDenied() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));

        assertThrows(AccessRestrictedException.class, () -> bookingService.cancelBooking(BOOKING_ID_1, OTHER_USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rebookCanceledBookingAccessDenied() {
        when(bookingRepository.findById(BOOKING_ID_2)).thenReturn(Optional.of(canceledBooking));

        assertThrows(AccessRestrictedException.class, () -> bookingService.rebookCanceledBooking(BOOKING_ID_2, updateRequest, OTHER_USER_ID));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void deleteBookingAccessDenied() {
        when(bookingRepository.findById(BOOKING_ID_1)).thenReturn(Optional.of(activeBooking));

        assertThrows(AccessRestrictedException.class, () -> bookingService.deleteBooking(BOOKING_ID_1, OTHER_USER_ID));
        verify(bookingRepository, never()).deleteById(any());
    }
}
