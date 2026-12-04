package com.example.ChatApplicationPowderedByAI.Controller;

import com.example.ChatApplicationPowderedByAI.DTO.ConversationResponseDTO;
import com.example.ChatApplicationPowderedByAI.DTO.CreateConversationRequestDTO;
import com.example.ChatApplicationPowderedByAI.DTO.MessageResponseDTO;
import com.example.ChatApplicationPowderedByAI.DTO.SendMessageRequestDTO;
import com.example.ChatApplicationPowderedByAI.Service.ChatAIService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ChatAIController {

    @Autowired
    private ChatAIService chatService;

    @PostMapping
    public ResponseEntity<ConversationResponseDTO> createConversation(
            @RequestBody(required = false) CreateConversationRequestDTO request,
            Principal principal) {
        ConversationResponseDTO response = chatService.createConversation(request, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 2. Get all conversations for the sidebar
    @GetMapping
    public ResponseEntity<List<ConversationResponseDTO>> getUserConversations(Principal principal) {
        return ResponseEntity.ok(chatService.getUserConversations(principal.getName()));
    }

    // 3. Load message history for a specific chat
    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<List<MessageResponseDTO>> getConversationMessages(
            @PathVariable Integer conversationId,
            Principal principal) {
        return ResponseEntity.ok(chatService.getConversationMessages(conversationId, principal.getName()));
    }

    // 4. Send a user prompt and get the AI reply
    @PostMapping("/{conversationId}/messages")
    public ResponseEntity<MessageResponseDTO> sendMessage(
            @PathVariable Integer conversationId,
            @Valid @RequestBody SendMessageRequestDTO request,
            Principal principal) {
        MessageResponseDTO aiReply = chatService.sendMessage(conversationId, request.content(), principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(aiReply);
    }

    // 5. Delete a conversation and its messages
    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> deleteConversation(
            @PathVariable Integer conversationId,
            Principal principal) {
        chatService.deleteConversation(conversationId, principal.getName());
        return ResponseEntity.noContent().build();
    }


}
