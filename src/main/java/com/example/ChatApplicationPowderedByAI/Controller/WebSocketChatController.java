package com.example.ChatApplicationPowderedByAI.Controller;


import com.example.ChatApplicationPowderedByAI.DTO.SendMessageRequestDTO;
import com.example.ChatApplicationPowderedByAI.Service.ChatAIService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
public class WebSocketChatController {

    private final ChatAIService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat/{conversationId}")
    public void handleChatMessage(
            @DestinationVariable Integer conversationId,
            @Payload SendMessageRequestDTO request,
            Principal principal) {

        if (principal == null) {
            throw new SecurityException(
                    "Authentication required"
            );
        }

        String username = principal.getName();

        String destination =
                "/queue/chat/" + conversationId;

        try {

            if (request.content() == null ||
                    request.content().isBlank()) {

                throw new IllegalArgumentException(
                        "Message cannot be empty"
                );
            }

            if (request.content().length() > 10000) {

                throw new IllegalArgumentException(
                        "Message is too long"
                );
            }

            chatService.streamMessage(
                    conversationId,
                    request.content(),
                    username,
                    chunk -> sendEvent(
                            username,
                            destination,
                            "CHUNK",
                            chunk
                    )
            );

            sendEvent(
                    username,
                    destination,
                    "DONE",
                    ""
            );

        } catch (Exception e) {

            log.warn(
                    "Chat generation failed for conversation {} ({})",
                    conversationId,
                    e.getClass().getSimpleName()
            );

            sendEvent(
                    username,
                    destination,
                    "ERROR",
                    "Unable to generate a response. Please try again."
            );
        }
    }

    private void sendEvent(
            String username,
            String destination,
            String type,
            String content) {

        messagingTemplate.convertAndSendToUser(
                username,
                destination,
                Map.of(
                        "type", type,
                        "content", content
                )
        );
    }
}