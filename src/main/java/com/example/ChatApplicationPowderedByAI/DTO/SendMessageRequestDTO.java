package com.example.ChatApplicationPowderedByAI.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequestDTO( @NotBlank(
        message = "Message content cannot be empty"
)
                                     @Size(
                                             max = 10000,
                                             message = "Message cannot exceed 10000 characters"
                                     )
                                     String content
) {
}
