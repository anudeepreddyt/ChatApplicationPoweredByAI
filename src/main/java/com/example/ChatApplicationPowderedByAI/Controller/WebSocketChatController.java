package com.example.ChatApplicationPowderedByAI.Controller;


import com.example.ChatApplicationPowderedByAI.DTO.SendMessageRequestDTO;
import com.example.ChatApplicationPowderedByAI.Service.ChatAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.Map;

@Controller
@RequestMapping("/api")
@RequiredArgsConstructor
public class WebSocketChatController {

    private final ChatAIService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat/{conversationId}")
    public void handleChatMessage(
            @DestinationVariable Integer conversationId,
            @Payload SendMessageRequestDTO request,
            Principal principal) {

        String username = principal.getName();
        String destination = "/queue/chat/" + conversationId;

        chatService.streamMessage(conversationId, request.content(), username, chunk ->
                messagingTemplate.convertAndSendToUser(
                        username,
                        destination,
                        Map.of("type", "CHUNK", "content", chunk)
                )
        );

        messagingTemplate.convertAndSendToUser(
                username,
                destination,
                Map.of("type", "DONE", "content", "")
        );
    }
}
