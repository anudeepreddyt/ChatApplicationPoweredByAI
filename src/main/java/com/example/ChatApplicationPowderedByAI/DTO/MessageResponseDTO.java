package com.example.ChatApplicationPowderedByAI.DTO;

import com.example.ChatApplicationPowderedByAI.Common.Sender;

import java.time.LocalDateTime;

public record MessageResponseDTO(Integer id,
                                 Sender sender,
                                 String content,
                                 LocalDateTime createdAt) {
}
