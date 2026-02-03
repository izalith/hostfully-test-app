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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BlockRepository blockRepository;
    private final PropertyRepository propertyRepository;

    @Transactional
    public Booking createBooking(CreateBookingRequest request, String userId) {
        validateDates(request.getStartDate(), request.getEndDate());
        validatePropertyExists(request.getPropertyId());
        checkForOverlaps(request.getPropertyId(), request.getStartDate(), request.getEndDate(), null);

        Booking booking = Booking.builder()
                .propertyId(request.getPropertyId())
                .guest(userId)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .status(BookingStatus.ACTIVE)
                .build();

        return bookingRepository.save(booking);
    }

    @Transactional(readOnly = true)
    public Booking getBooking(UUID id) {
        return findBookingById(id);
    }

    @Transactional
    public Booking updateBooking(UUID id, UpdateBookingRequest request, String userId) {
        Booking booking = findBookingById(id);
        if (booking.getStatus() == BookingStatus.CANCELED) {
            throw new InvalidBookingStateException("Cannot update a canceled booking. Use rebook endpoint instead.");
        }
        validateBookingOwnership(booking, userId);
        validateDates(request.getStartDate(), request.getEndDate());
        checkForOverlaps(booking.getPropertyId(), request.getStartDate(), request.getEndDate(), id);

        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());

        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking cancelBooking(UUID id, String userId) {
        Booking booking = findBookingById(id);
        if (booking.getStatus() == BookingStatus.CANCELED) {
            throw new InvalidBookingStateException("Booking is already canceled");
        }
        validateBookingOwnership(booking, userId);

        booking.setStatus(BookingStatus.CANCELED);
        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking rebookCanceledBooking(UUID id, UpdateBookingRequest request, String userId) {
        Booking booking = findBookingById(id);
        if (booking.getStatus() != BookingStatus.CANCELED) {
            throw new InvalidBookingStateException("Only canceled bookings can be rebooked");
        }
        validateBookingOwnership(booking, userId);
        validateDates(request.getStartDate(), request.getEndDate());
        checkForOverlaps(booking.getPropertyId(), request.getStartDate(), request.getEndDate(), id);

        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setStatus(BookingStatus.ACTIVE);

        return bookingRepository.save(booking);
    }

    @Transactional
    public void deleteBooking(UUID id, String userId) {
        Booking booking = findBookingById(id);
        validateBookingOwnership(booking, userId);
        booking.setStatus(BookingStatus.DELETED);
        bookingRepository.save(booking);
    }

    private Booking findBookingById(UUID id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", id));
        if (booking.getStatus() == BookingStatus.DELETED) {
            throw new ResourceNotFoundException("Booking", id);
        }
        return booking;
    }

    private void validatePropertyExists(UUID propertyId) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new ResourceNotFoundException("Property", propertyId);
        }
    }

    private void validateBookingOwnership(Booking booking, String userId) {
        if (!booking.getGuest().equals(userId)) {
            throw new AccessRestrictedException("You do not have permission to block this property");
        }
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("End date must be after start date");
        }
        LocalDate now = LocalDate.now();
        if (startDate.isBefore(now) || endDate.isBefore(now)) {
            throw new IllegalArgumentException("Booking dates cannot be in the past");
        }
    }

    private void checkForOverlaps(UUID propertyId, LocalDate startDate, LocalDate endDate, UUID excludeBookingId) {
        // Check for overlapping active bookings
        List<Booking> overlappingBookings = bookingRepository.findOverlappingActiveBookings(
                propertyId, startDate, endDate, excludeBookingId);

        if (!overlappingBookings.isEmpty()) {
            Booking existingBooking = overlappingBookings.get(0);
            String message = String.format(
                    "The requested dates overlap with an existing booking for this property (%s to %s)",
                    existingBooking.getStartDate(), existingBooking.getEndDate());
            throw new BookingConflictException(message);
        }

        // Check for overlapping blocks
        List<Block> overlappingBlocks = blockRepository.findOverlappingBlocks(
                propertyId, startDate, endDate, null);

        if (!overlappingBlocks.isEmpty()) {
            Block existingBlock = overlappingBlocks.get(0);
            String message = String.format(
                    "The requested dates overlap with an existing block for this property (%s to %s)",
                    existingBlock.getStartDate(), existingBlock.getEndDate());
            throw new BookingConflictException(message);
        }
    }

}
