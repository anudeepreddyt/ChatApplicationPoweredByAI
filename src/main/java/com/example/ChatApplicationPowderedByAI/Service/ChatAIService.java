package com.example.ChatApplicationPowderedByAI.Service;

import com.example.ChatApplicationPowderedByAI.Common.Category;
import com.example.ChatApplicationPowderedByAI.Common.Sender;
import com.example.ChatApplicationPowderedByAI.DTO.ConversationResponseDTO;
import com.example.ChatApplicationPowderedByAI.DTO.CreateConversationRequestDTO;
import com.example.ChatApplicationPowderedByAI.DTO.MessageResponseDTO;
import com.example.ChatApplicationPowderedByAI.Entites.ConversationEntity;
import com.example.ChatApplicationPowderedByAI.Entites.MessageEntity;
import com.example.ChatApplicationPowderedByAI.Entites.UserEntity;
import com.example.ChatApplicationPowderedByAI.Repository.ConversationRepository;
import com.example.ChatApplicationPowderedByAI.Repository.MessageRepository;
import com.example.ChatApplicationPowderedByAI.Repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class ChatAIService {

    @Autowired
    private  UserRepository userRepository;
    @Autowired
    private  ConversationRepository conversationRepository;
    @Autowired
    private  MessageRepository messageRepository;
    @Autowired
    private  AiChatService aiChatService;

    // 1. Create a new conversation
    public ConversationResponseDTO createConversation(CreateConversationRequestDTO request, String username) {
        UserEntity user = getUserByUsername(username);

        String title = (request != null && request.title() != null && !request.title().isBlank())
                ? request.title()
                : "New Chat";

        Category category = (request != null && request.category() != null)
                ? request.category()
                : Category.CASUAL;

        ConversationEntity conversation = ConversationEntity.builder()
                .title(title)
                .category(category)
                .userEntity(user)
                .build();

        ConversationEntity saved = conversationRepository.save(conversation);
        return toConversationDTO(saved);
    }

    // 2. Get all conversations for the sidebar
    public List<ConversationResponseDTO> getUserConversations(String username) {
        UserEntity user = getUserByUsername(username);
        return conversationRepository.findByUserEntityIdOrderByUpdatedAtDesc(user.getId())
                .stream()
                .map(this::toConversationDTO)
                .toList();
    }

    // 3. Get full message history for a conversation
    public List<MessageResponseDTO> getConversationMessages(Integer conversationId, String username) {
        UserEntity user = getUserByUsername(username);
        getOwnedConversation(conversationId, user.getId()); // Ownership check

        return messageRepository.findByConversationEntityIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(this::toMessageDTO)
                .toList();
    }

    // 4. Send a user message and get the AI response
    @Transactional
    public MessageResponseDTO sendMessage(Integer conversationId, String content, String username) {
        UserEntity user = getUserByUsername(username);
        ConversationEntity conversation = getOwnedConversation(conversationId, user.getId());

        // Fetch the last 10 messages BEFORE saving the new one, then reverse to chronological order
        List<MessageEntity> recentHistory = new ArrayList<>(
                messageRepository.findTop10ByConversationEntityIdOrderByCreatedAtDesc(conversationId)
        );
        Collections.reverse(recentHistory);

        // Save user's message
        MessageEntity userMessage = MessageEntity.builder()
                .conversationEntity(conversation)
                .sender(Sender.USER)
                .content(content)
                .build();
        messageRepository.save(userMessage);

        // Auto-generate a title from the first prompt if it's still "New Chat"
        if ("New Chat".equals(conversation.getTitle())) {
            String autoTitle = content.length() > 40 ? content.substring(0, 40) + "..." : content;
            conversation.setTitle(autoTitle);
        }

        // Build personalized system prompt
        String botName = user.getChatBotName() != null ? user.getChatBotName() : "AI Assistant";
        String systemPrompt = String.format(
                "You are %s. Respond in a %s tone. Be helpful, clear, and concise.",
                botName,
                conversation.getCategory().name().toLowerCase()
        );

        // Call AI model
        String aiReplyText = aiChatService.generateResponse(systemPrompt, recentHistory, content);

        // Save AI's response
        MessageEntity aiMessage = MessageEntity.builder()
                .conversationEntity(conversation)
                .sender(Sender.AI)
                .content(aiReplyText)
                .build();
        MessageEntity savedAiMessage = messageRepository.save(aiMessage);

        // Bump updatedAt so this chat moves to the top of the sidebar
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);

        return toMessageDTO(savedAiMessage);
    }

    // 5. Delete a conversation and all its messages
    @Transactional
    public void deleteConversation(Integer conversationId, String username) {
        UserEntity user = getUserByUsername(username);
        ConversationEntity conversation = getOwnedConversation(conversationId, user.getId());

        messageRepository.deleteByConversationEntityId(conversationId);
        conversationRepository.delete(conversation);
    }

    // --- Helper Methods ---

    private UserEntity getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    private ConversationEntity getOwnedConversation(Integer conversationId, Integer userId) {
        return conversationRepository.findByIdAndUserEntityId(conversationId, userId)
                .orElseThrow(() -> new RuntimeException("Conversation not found or access denied"));
    }

    private ConversationResponseDTO toConversationDTO(ConversationEntity c) {
        return new ConversationResponseDTO(
                c.getId(),
                c.getTitle(),
                c.getCategory(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    private MessageResponseDTO toMessageDTO(MessageEntity m) {
        return new MessageResponseDTO(
                m.getId(),
                m.getSender(),
                m.getContent(),
                m.getCreatedAt()
        );
    }

    // Add import: import java.util.function.Consumer;

    @Transactional
    public void streamMessage(Integer conversationId, String content, String username, Consumer<String> onChunk) {
        UserEntity user = getUserByUsername(username);
        ConversationEntity conversation = getOwnedConversation(conversationId, user.getId());

        List<MessageEntity> recentHistory = new ArrayList<>(
                messageRepository.findTop10ByConversationEntityIdOrderByCreatedAtDesc(conversationId)
        );
        Collections.reverse(recentHistory);

        // 1. Save user message
        messageRepository.save(MessageEntity.builder()
                .conversationEntity(conversation)
                .sender(Sender.USER)
                .content(content)
                .build());

        if ("New Chat".equals(conversation.getTitle())) {
            String autoTitle = content.length() > 40 ? content.substring(0, 40) + "..." : content;
            conversation.setTitle(autoTitle);
        }

        String botName = user.getChatBotName() != null ? user.getChatBotName() : "AI Assistant";
        String systemPrompt = String.format(
                "You are %s. Respond in a %s tone. Be helpful, clear, and concise.",
                botName,
                conversation.getCategory().name().toLowerCase()
        );

        // 2. Stream AI chunks live & collect the full reply
        StringBuilder fullReply = new StringBuilder();
        aiChatService.streamResponse(
                        systemPrompt,
                        recentHistory,
                        content
                )
                .timeout(Duration.ofSeconds(60))
                .doOnNext(chunk -> {
                    fullReply.append(chunk);
                    onChunk.accept(chunk);
                })
                .blockLast(Duration.ofMinutes(3));

        if (fullReply.toString().isBlank()) {
            throw new IllegalStateException(
                    "AI returned an empty response"
            );
        }

        // 3. Save complete AI reply to PostgreSQL
        messageRepository.save(MessageEntity.builder()
                .conversationEntity(conversation)
                .sender(Sender.AI)
                .content(fullReply.toString())
                .build());

        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);
    }
}

