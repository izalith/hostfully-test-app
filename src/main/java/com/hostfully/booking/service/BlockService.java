package com.hostfully.booking.service;

import com.hostfully.booking.dto.BlockResponse;
import com.hostfully.booking.dto.CreateBlockRequest;
import com.hostfully.booking.dto.UpdateBlockRequest;
import com.hostfully.booking.exception.AccessRestrictedException;
import com.hostfully.booking.exception.BookingConflictException;
import com.hostfully.booking.exception.InvalidBookingStateException;
import com.hostfully.booking.exception.ResourceNotFoundException;
import com.hostfully.booking.model.Block;
import com.hostfully.booking.model.BlockStatus;
import com.hostfully.booking.model.Booking;
import com.hostfully.booking.model.Property;
import com.hostfully.booking.repository.BlockRepository;
import com.hostfully.booking.repository.BookingRepository;
import com.hostfully.booking.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BlockService {

    private final BlockRepository blockRepository;
    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;

    @Transactional
    public Block createBlock(CreateBlockRequest request, String userId) {
        validateDates(request.getStartDate(), request.getEndDate());
        validateProperty(request.getPropertyId(), userId);
        checkForOverlappingBookings(request.getPropertyId(), request.getStartDate(), request.getEndDate());
        checkForOverlappingBlocks(request.getPropertyId(), request.getStartDate(), request.getEndDate(), null);

        Block block = Block.builder()
                .propertyId(request.getPropertyId())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .reason(request.getReason())
                .status(BlockStatus.ACTIVE)
                .build();

        Block savedBlock = blockRepository.save(block);
        return savedBlock;
    }

    @Transactional(readOnly = true)
    public Block getBlock(UUID id) {
        Block block = findBlockById(id);
        if (block.getStatus() == BlockStatus.DELETED) {
            throw new ResourceNotFoundException("Block", id);
        }
        return block;
    }

    @Transactional
    public Block updateBlock(UUID id, UpdateBlockRequest request, String userId) {
        Block block = findBlockById(id);

        if (block.getStatus() == BlockStatus.DELETED) {
            throw new InvalidBookingStateException("Cannot update a deleted block");
        }
        validateProperty(block.getPropertyId(), userId);
        validateDates(request.getStartDate(), request.getEndDate());
        checkForOverlappingBookingsExcludingBlock(block.getPropertyId(), request.getStartDate(),
                request.getEndDate(), id);
        checkForOverlappingBlocks(block.getPropertyId(), request.getStartDate(), request.getEndDate(), id);

        block.setStartDate(request.getStartDate());
        block.setEndDate(request.getEndDate());
        block.setReason(request.getReason());

        return blockRepository.save(block);
    }

    @Transactional
    public void deleteBlock(UUID id, String userId) {
        Block block = findBlockById(id);

        if (block.getStatus() == BlockStatus.DELETED) {
            throw new InvalidBookingStateException("Block is already deleted");
        }
        validateProperty(block.getPropertyId(), userId);

        block.setStatus(BlockStatus.DELETED);
        blockRepository.save(block);
    }

    private Block findBlockById(UUID id) {
        return blockRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Block", id));
    }

    private void validateProperty(UUID propertyId, String userId) {
        Optional<Property> property = propertyRepository.findById(propertyId);
        if (property.isEmpty()) {
            throw new ResourceNotFoundException("Property", propertyId);
        }
        if (!property.get().getUserId().equals(userId)) {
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
            throw new IllegalArgumentException("Start date and end date cannot be in the past");
        }
    }

    private void checkForOverlappingBookings(UUID propertyId, LocalDate startDate, LocalDate endDate) {
        List<Booking> overlappingBookings = bookingRepository.findOverlappingActiveBookings(
                propertyId, startDate, endDate, null);

        if (!overlappingBookings.isEmpty()) {
            throw new BookingConflictException(
                    "Cannot create block: there are active bookings during the specified period");
        }
    }

    private void checkForOverlappingBookingsExcludingBlock(UUID propertyId, LocalDate startDate,
                                                           LocalDate endDate, UUID blockId) {
        List<Booking> overlappingBookings = bookingRepository.findOverlappingActiveBookings(
                propertyId, startDate, endDate, null);

        if (!overlappingBookings.isEmpty()) {
            throw new BookingConflictException(
                    "Cannot update block: there are active bookings during the specified period");
        }
    }

    private void checkForOverlappingBlocks(UUID propertyId, LocalDate startDate, LocalDate endDate, UUID excludeBlockId) {
        List<Block> overlappingBlocks = blockRepository.findOverlappingBlocks(
                propertyId, startDate, endDate, excludeBlockId);

        if (!overlappingBlocks.isEmpty()) {
            throw new BookingConflictException(
                    "The requested dates overlap with an existing block for this property");
        }
    }

}
