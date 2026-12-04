package com.example.ChatApplicationPowderedByAI.DTO;

import com.example.ChatApplicationPowderedByAI.Common.Category;

import java.time.LocalDateTime;

public record ConversationResponseDTO(Integer id, String title, Category category, LocalDateTime createdAt,LocalDateTime updatedAt) {
}
