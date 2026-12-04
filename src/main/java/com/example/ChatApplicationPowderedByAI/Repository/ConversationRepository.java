package com.example.ChatApplicationPowderedByAI.Repository;

import com.example.ChatApplicationPowderedByAI.Entites.ConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<ConversationEntity,Integer> {
    // Loads all chats for the sidebar, newest activity first
    List<ConversationEntity> findByUserEntityIdOrderByUpdatedAtDesc(Integer userId);

    // Ensures a user can only access or delete their own conversation
    Optional<ConversationEntity> findByIdAndUserEntityId(Integer id, Integer userId);
}
