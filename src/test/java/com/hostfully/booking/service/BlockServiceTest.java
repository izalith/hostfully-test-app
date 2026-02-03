package com.hostfully.booking.service;

import com.hostfully.booking.dto.CreateBlockRequest;
import com.hostfully.booking.dto.UpdateBlockRequest;
import com.hostfully.booking.exception.AccessRestrictedException;
import com.hostfully.booking.exception.BookingConflictException;
import com.hostfully.booking.exception.ResourceNotFoundException;
import com.hostfully.booking.model.Block;
import com.hostfully.booking.model.BlockStatus;
import com.hostfully.booking.model.Booking;
import com.hostfully.booking.model.BookingStatus;
import com.hostfully.booking.model.Property;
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
class BlockServiceTest {

    @Mock
    private BlockRepository blockRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private BlockService blockService;

    private CreateBlockRequest createRequest;
    private UpdateBlockRequest updateRequest;
    private Block block;
    private Booking activeBooking;
    private Property property;

    private static final UUID PROPERTY_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");
    private static final UUID BLOCK_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440030");
    private static final UUID BOOKING_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440010");
    private static final String USER_ID = "testuser";
    private static final String OTHER_USER_ID = "otheruser";

    @BeforeEach
    void setUp() {
        createRequest = CreateBlockRequest.builder()
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .reason("Maintenance")
                .build();

        updateRequest = UpdateBlockRequest.builder()
                .startDate(LocalDate.now().plusDays(2))
                .endDate(LocalDate.now().plusDays(6))
                .reason("Renovation")
                .build();

        block = Block.builder()
                .id(BLOCK_ID)
                .propertyId(PROPERTY_ID)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .reason("Maintenance")
                .status(BlockStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        activeBooking = Booking.builder()
                .id(BOOKING_ID)
                .propertyId(PROPERTY_ID)
                .guest("John Doe")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(5))
                .status(BookingStatus.ACTIVE)
                .build();

        property = Property.builder()
                .id(PROPERTY_ID)
                .name("Test Property")
                .userId(USER_ID)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createBlockSuccess() {
        // given
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(blockRepository.save(any(Block.class))).thenReturn(block);

        // when
        Block response = blockService.createBlock(createRequest, USER_ID);

        // then
        assertNotNull(response);
        assertEquals(BLOCK_ID, response.getId());
        assertEquals("Maintenance", response.getReason());
        verify(blockRepository).save(any(Block.class));
    }

    @Test
    void createBlockPropertyNotFound() {
        // given
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.empty());

        // when and then
        assertThrows(ResourceNotFoundException.class, () -> blockService.createBlock(createRequest, USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void createBlockOverlappingBooking() {
        // given
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), any()))
                .thenReturn(List.of(activeBooking));

        // when and then
        assertThrows(BookingConflictException.class, () -> blockService.createBlock(createRequest, USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void createBlockInvalidDates() {
        // given
        createRequest.setStartDate(LocalDate.now().plusDays(5));
        createRequest.setEndDate(LocalDate.now().plusDays(1));

        // when and then
        assertThrows(IllegalArgumentException.class, () -> blockService.createBlock(createRequest, USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void getBlockSuccess() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.of(block));

        Block response = blockService.getBlock(BLOCK_ID);

        assertNotNull(response);
        assertEquals(BLOCK_ID, response.getId());
        assertEquals("Maintenance", response.getReason());
    }

    @Test
    void getDeletedBlockThrowsNotFoundException() {
        Block deletedBlock = Block.builder()
                .id(BLOCK_ID)
                .propertyId(PROPERTY_ID)
                .status(BlockStatus.DELETED)
                .build();
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.of(deletedBlock));

        assertThrows(ResourceNotFoundException.class, () -> blockService.getBlock(BLOCK_ID));
    }

    @Test
    void getBlockNotFound() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> blockService.getBlock(BLOCK_ID));
    }

    @Test
    void updateBlockSuccess() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.of(block));
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(blockRepository.save(any(Block.class))).thenAnswer(i -> i.getArgument(0));

        Block response = blockService.updateBlock(BLOCK_ID, updateRequest, USER_ID);

        assertNotNull(response);
        assertEquals("Renovation", response.getReason());
        assertEquals(updateRequest.getStartDate(), response.getStartDate());
        verify(blockRepository).save(any(Block.class));
    }

    @Test
    void updateBlockNotFound() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> blockService.updateBlock(BLOCK_ID, updateRequest, USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void updateBlockOverlappingBooking() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.of(block));
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));
        when(bookingRepository.findOverlappingActiveBookings(any(UUID.class), any(), any(), any()))
                .thenReturn(List.of(activeBooking));

        assertThrows(BookingConflictException.class, () -> blockService.updateBlock(BLOCK_ID, updateRequest, USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void deleteBlockSuccess() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.of(block));
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));
        when(blockRepository.save(any(Block.class))).thenAnswer(i -> i.getArgument(0));

        blockService.deleteBlock(BLOCK_ID, USER_ID);

        verify(blockRepository).save(argThat(b -> b.getStatus() == BlockStatus.DELETED));
    }

    @Test
    void deleteBlockNotFound() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> blockService.deleteBlock(BLOCK_ID, USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void createBlockAccessDenied() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));

        assertThrows(AccessRestrictedException.class, () -> blockService.createBlock(createRequest, OTHER_USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void updateBlockAccessDenied() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.of(block));
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));

        assertThrows(AccessRestrictedException.class, () -> blockService.updateBlock(BLOCK_ID, updateRequest, OTHER_USER_ID));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void deleteBlockAccessDenied() {
        when(blockRepository.findById(BLOCK_ID)).thenReturn(Optional.of(block));
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));

        assertThrows(AccessRestrictedException.class, () -> blockService.deleteBlock(BLOCK_ID, OTHER_USER_ID));
        verify(blockRepository, never()).deleteById(any());
    }
}
