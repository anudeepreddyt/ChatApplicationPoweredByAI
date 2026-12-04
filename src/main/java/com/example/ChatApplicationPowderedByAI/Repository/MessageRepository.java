package com.example.ChatApplicationPowderedByAI.Repository;


import com.example.ChatApplicationPowderedByAI.Entites.MessageEntity;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<MessageEntity, Integer> {

    List<MessageEntity> findByConversationEntityIdOrderByCreatedAtAsc(Integer conversationId);

    // Fetches the last 10 messages to send as context to the AI (reverse it in your service)
    List<MessageEntity> findTop10ByConversationEntityIdOrderByCreatedAtDesc(Integer conversationId);

    // Useful when deleting a conversation
    void deleteByConversationEntityId(Integer conversationId);
}
