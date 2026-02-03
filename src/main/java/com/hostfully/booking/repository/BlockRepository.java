package com.hostfully.booking.repository;

import com.hostfully.booking.generated.tables.records.BlockRecord;
import com.hostfully.booking.model.Block;
import com.hostfully.booking.model.BlockStatus;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.hostfully.booking.generated.Tables.BLOCK;

@Repository
@RequiredArgsConstructor
public class BlockRepository {

    private final DSLContext dsl;

    public Block save(Block block) {
        if (block.getId() == null) {
            return insert(block);
        } else {
            return update(block);
        }
    }

    private Block insert(Block block) {
        LocalDateTime now = LocalDateTime.now();
        UUID id = UUID.randomUUID();

        BlockRecord record = dsl.newRecord(BLOCK);
        record.setId(id);
        record.setPropertyId(block.getPropertyId());
        record.setStartDate(block.getStartDate());
        record.setEndDate(block.getEndDate());
        record.setReason(block.getReason());
        record.setStatus(block.getStatus().name());
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        record.store();

        block.setId(id);
        block.setCreatedAt(now);
        block.setUpdatedAt(now);
        return block;
    }

    private Block update(Block block) {
        LocalDateTime now = LocalDateTime.now();

        dsl.update(BLOCK)
                .set(BLOCK.START_DATE, block.getStartDate())
                .set(BLOCK.END_DATE, block.getEndDate())
                .set(BLOCK.REASON, block.getReason())
                .set(BLOCK.STATUS, block.getStatus().name())
                .set(BLOCK.UPDATED_AT, now)
                .where(BLOCK.ID.eq(block.getId()))
                .execute();

        block.setUpdatedAt(now);
        return block;
    }

    public Optional<Block> findById(UUID id) {
        return dsl.selectFrom(BLOCK)
                .where(BLOCK.ID.eq(id))
                .fetchOptional()
                .map(this::mapToBlock);
    }

    public void deleteById(UUID id) {
        dsl.deleteFrom(BLOCK)
                .where(BLOCK.ID.eq(id))
                .execute();
    }

    public List<Block> findOverlappingBlocks(UUID propertyId, LocalDate startDate, LocalDate endDate, UUID excludeBlockId) {
        var query = dsl.selectFrom(BLOCK)
                .where(BLOCK.PROPERTY_ID.eq(propertyId))
                .and(BLOCK.STATUS.eq(BlockStatus.ACTIVE.name()))
                .and(BLOCK.START_DATE.lessThan(endDate))
                .and(BLOCK.END_DATE.greaterThan(startDate));

        if (excludeBlockId != null) {
            query = query.and(BLOCK.ID.notEqual(excludeBlockId));
        }

        return query.fetch().map(this::mapToBlock);
    }

    public List<Block> findByPropertyId(UUID propertyId) {
        return dsl.selectFrom(BLOCK)
                .where(BLOCK.PROPERTY_ID.eq(propertyId))
                .fetch()
                .map(this::mapToBlock);
    }

    private Block mapToBlock(BlockRecord record) {
        return Block.builder()
                .id(record.getId())
                .propertyId(record.getPropertyId())
                .startDate(record.getStartDate())
                .endDate(record.getEndDate())
                .reason(record.getReason())
                .status(BlockStatus.valueOf(record.getStatus()))
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }
}
