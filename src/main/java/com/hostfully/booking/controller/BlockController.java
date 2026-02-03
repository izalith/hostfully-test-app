package com.hostfully.booking.controller;

import com.hostfully.booking.dto.BlockResponse;
import com.hostfully.booking.dto.CreateBlockRequest;
import com.hostfully.booking.dto.UpdateBlockRequest;
import com.hostfully.booking.model.Block;
import com.hostfully.booking.service.BlockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/blocks")
@RequiredArgsConstructor
public class BlockController {

    private final BlockService blockService;

    @PostMapping
    public ResponseEntity<BlockResponse> createBlock(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody CreateBlockRequest request) {
        Block response = blockService.createBlock(request, user.getUsername());
        return new ResponseEntity<>(toResponse(response), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BlockResponse> getBlock(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id) {
        Block response = blockService.getBlock(id);
        return ResponseEntity.ok(toResponse(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BlockResponse> updateBlock(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBlockRequest request) {
        Block response = blockService.updateBlock(id, request, user.getUsername());
        return ResponseEntity.ok(toResponse(response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBlock(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID id) {
        blockService.deleteBlock(id, user.getUsername());
        return ResponseEntity.accepted().build();
    }


    private BlockResponse toResponse(Block block) {
        return BlockResponse.builder()
                .id(block.getId())
                .propertyId(block.getPropertyId())
                .startDate(block.getStartDate())
                .endDate(block.getEndDate())
                .reason(block.getReason())
                .createdAt(block.getCreatedAt())
                .updatedAt(block.getUpdatedAt())
                .build();
    }
}
