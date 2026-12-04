package com.example.ChatApplicationPowderedByAI.Service;

import com.example.ChatApplicationPowderedByAI.Common.Sender;
import com.example.ChatApplicationPowderedByAI.Entites.MessageEntity;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import reactor.core.publisher.Flux;

import java.util.Collections;
import java.util.List;


@Service
public class AiChatService {

    private final ChatClient chatClient;

    // Spring AI auto-configures this builder with your GEMINI_API_KEY and gemini-3.8-flash
    public AiChatService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public String generateResponse(String systemPrompt, List<MessageEntity> history, String latestUserMessage) {
        List<Message> chatHistory = (history == null)
                ? Collections.emptyList()
                : history.stream()
                .map(msg -> msg.getSender() == Sender.USER
                        ? (Message) new UserMessage(msg.getContent())
                        : (Message) new AssistantMessage(msg.getContent()))
                .toList();

        try {
            String response = chatClient.prompt()
                    .system(systemPrompt)
                    .messages(chatHistory)
                    .user(latestUserMessage)
                    .call()
                    .content();

            return (response != null && !response.isBlank())
                    ? response
                    : "I couldn't generate a response. Please try again.";

        } catch (Exception e) {
            throw new RuntimeException("AI service error: " + e.getMessage(), e);
        }
    }

    public Flux<String> streamResponse(String systemPrompt, List<MessageEntity> history, String latestUserMessage) {
        List<Message> chatHistory = (history == null)
                ? Collections.emptyList()
                : history.stream()
                .map(msg -> msg.getSender() == Sender.USER
                        ? (Message) new UserMessage(msg.getContent())
                        : (Message) new AssistantMessage(msg.getContent()))
                .toList();

        return chatClient.prompt()
                .system(systemPrompt)
                .messages(chatHistory)
                .user(latestUserMessage)
                .stream()
                .content();
    }
}
