package com.example.ChatApplicationPowderedByAI.DTO;

import com.example.ChatApplicationPowderedByAI.Common.Category;


public record CreateConversationRequestDTO(String title,
                                           Category category)
{}

