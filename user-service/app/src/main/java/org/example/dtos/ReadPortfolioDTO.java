package org.example.dtos;

import java.time.LocalDateTime;

public record ReadPortfolioDTO(
        String id,
        String userId,
        String name,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
