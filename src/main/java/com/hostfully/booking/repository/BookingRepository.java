package com.hostfully.booking.repository;

import com.hostfully.booking.generated.tables.records.BookingRecord;
import com.hostfully.booking.model.Booking;
import com.hostfully.booking.model.BookingStatus;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.hostfully.booking.generated.Tables.BOOKING;

@Repository
@RequiredArgsConstructor
public class BookingRepository {

    private final DSLContext dsl;

    public Booking save(Booking booking) {
        if (booking.getId() == null) {
            return insert(booking);
        } else {
            return update(booking);
        }
    }

    private Booking insert(Booking booking) {
        LocalDateTime now = LocalDateTime.now();
        UUID id = UUID.randomUUID();

        BookingRecord record = dsl.newRecord(BOOKING);
        record.setId(id);
        record.setPropertyId(booking.getPropertyId());
        record.setGuest(booking.getGuest());
        record.setStartDate(booking.getStartDate());
        record.setEndDate(booking.getEndDate());
        record.setStatus(booking.getStatus().name());
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        record.store();

        booking.setId(id);
        booking.setCreatedAt(now);
        booking.setUpdatedAt(now);
        return booking;
    }

    private Booking update(Booking booking) {
        LocalDateTime now = LocalDateTime.now();

        dsl.update(BOOKING)
                .set(BOOKING.GUEST, booking.getGuest())
                .set(BOOKING.START_DATE, booking.getStartDate())
                .set(BOOKING.END_DATE, booking.getEndDate())
                .set(BOOKING.STATUS, booking.getStatus().name())
                .set(BOOKING.UPDATED_AT, now)
                .where(BOOKING.ID.eq(booking.getId()))
                .execute();

        booking.setUpdatedAt(now);
        return booking;
    }

    public Optional<Booking> findById(UUID id) {
        return dsl.selectFrom(BOOKING)
                .where(BOOKING.ID.eq(id))
                .fetchOptional()
                .map(this::mapToBooking);
    }


    public Optional<Booking> findByIdAndUser(UUID id, String userId) {
        return dsl.selectFrom(BOOKING)
                .where(BOOKING.ID.eq(id)
                        .and(BOOKING.GUEST.eq(userId)))
                .fetchOptional()
                .map(this::mapToBooking);
    }

    public void deleteById(UUID id) {
        dsl.deleteFrom(BOOKING)
                .where(BOOKING.ID.eq(id))
                .execute();
    }

    public List<Booking> findOverlappingActiveBookings(UUID propertyId, LocalDate startDate, LocalDate endDate, UUID excludeBookingId) {
        var query = dsl.selectFrom(BOOKING)
                .where(BOOKING.PROPERTY_ID.eq(propertyId))
                .and(BOOKING.STATUS.eq(BookingStatus.ACTIVE.name()))
                .and(BOOKING.START_DATE.lessThan(endDate))
                .and(BOOKING.END_DATE.greaterThan(startDate));

        if (excludeBookingId != null) {
            query = query.and(BOOKING.ID.notEqual(excludeBookingId));
        }

        return query.fetch().map(this::mapToBooking);
    }

    public List<Booking> findByPropertyId(UUID propertyId) {
        return dsl.selectFrom(BOOKING)
                .where(BOOKING.PROPERTY_ID.eq(propertyId))
                .fetch()
                .map(this::mapToBooking);
    }

    private Booking mapToBooking(BookingRecord record) {
        return Booking.builder()
                .id(record.getId())
                .propertyId(record.getPropertyId())
                .guest(record.getGuest())
                .startDate(record.getStartDate())
                .endDate(record.getEndDate())
                .status(BookingStatus.valueOf(record.getStatus()))
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }
}
