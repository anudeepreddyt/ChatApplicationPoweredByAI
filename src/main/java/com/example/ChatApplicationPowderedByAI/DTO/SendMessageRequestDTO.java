package com.example.ChatApplicationPowderedByAI.DTO;

import jakarta.validation.constraints.NotBlank;

public record SendMessageRequestDTO(@NotBlank(message = "Message content cannot be empty")
                                    String content) {
}
