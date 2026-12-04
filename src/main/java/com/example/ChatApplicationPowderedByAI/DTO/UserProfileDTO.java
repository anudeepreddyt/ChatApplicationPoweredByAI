package com.example.ChatApplicationPowderedByAI.DTO;

import java.time.LocalDateTime;

public record UserProfileDTO(

        Integer id,
        String username,
        String email,
        String chatBotName,
        LocalDateTime createdAt

) {
}