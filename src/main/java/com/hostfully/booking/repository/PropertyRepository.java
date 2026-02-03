package com.hostfully.booking.repository;

import com.hostfully.booking.generated.tables.records.PropertyRecord;
import com.hostfully.booking.model.Property;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

import static com.hostfully.booking.generated.Tables.PROPERTY;

@Repository
@RequiredArgsConstructor
public class PropertyRepository {

    private final DSLContext dsl;

    public Optional<Property> findById(UUID id) {
        return dsl.selectFrom(PROPERTY)
                .where(PROPERTY.ID.eq(id))
                .fetchOptional()
                .map(this::mapToProperty);
    }

    public boolean existsById(UUID id) {
        return dsl.fetchExists(
                dsl.selectFrom(PROPERTY)
                        .where(PROPERTY.ID.eq(id))
        );
    }

    private Property mapToProperty(PropertyRecord record) {
        return Property.builder()
                .id(record.getId())
                .name(record.getName())
                .userId(record.getUserid())
                .description(record.getDescription())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }
}
