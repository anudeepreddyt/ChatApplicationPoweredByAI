package com.example.ChatApplicationPowderedByAI.Configuration;

import com.example.ChatApplicationPowderedByAI.Repository.BlockedTokenRepository;
import com.example.ChatApplicationPowderedByAI.Repository.ConversationRepository;
import com.example.ChatApplicationPowderedByAI.Repository.UserRepository;
import com.example.ChatApplicationPowderedByAI.Service.JWTService;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private final JWTService jwtService;
    private final UserDetailsService userDetailsService;
    private final BlockedTokenRepository blockedTokenRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;

    @Override
    public void configureMessageBroker(
            MessageBrokerRegistry config) {

        config.enableSimpleBroker("/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(
            StompEndpointRegistry registry) {

        registry.addEndpoint("/ws")
                .setAllowedOrigins(
                        "http://localhost:5173",
                        "http://localhost:3000"
                );
    }

    @Override
    public void configureClientInboundChannel(
            ChannelRegistration registration) {

        registration.interceptors(new ChannelInterceptor() {

            @Override
            public Message<?> preSend(
                    Message<?> message,
                    MessageChannel channel) {

                StompHeaderAccessor accessor =
                        MessageHeaderAccessor.getAccessor(
                                message,
                                StompHeaderAccessor.class
                        );

                if (accessor == null) {
                    return message;
                }

                StompCommand command = accessor.getCommand();

                if (StompCommand.CONNECT.equals(command)) {

                    authenticateConnection(accessor);

                } else if (
                        StompCommand.SEND.equals(command) ||
                                StompCommand.SUBSCRIBE.equals(command)
                ) {

                    validateSession(accessor);
                    authorizeDestination(accessor, command);

                }

                return message;
            }
        });
    }

    private void authenticateConnection(
            StompHeaderAccessor accessor) {

        String authHeader =
                accessor.getFirstNativeHeader("Authorization");

        if (authHeader == null ||
                !authHeader.startsWith("Bearer ")) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        String token = authHeader.substring(7);

        try {

            if (blockedTokenRepository.existsByToken(token)) {
                throw new AccessDeniedException(
                        "Session expired"
                );
            }

            String username =
                    jwtService.extractUsername(token);

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            if (!jwtService.isValid(token, userDetails)) {

                throw new AccessDeniedException(
                        "Invalid authentication"
                );
            }

            accessor.setUser(
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    )
            );

            if (accessor.getSessionAttributes() == null) {
                throw new AccessDeniedException(
                        "Session unavailable"
                );
            }

            accessor.getSessionAttributes()
                    .put("JWT_TOKEN", token);

        } catch (RuntimeException e) {

            throw new AccessDeniedException(
                    "Invalid or expired authentication"
            );
        }
    }

    private void validateSession(
            StompHeaderAccessor accessor) {

        if (accessor.getUser() == null ||
                accessor.getSessionAttributes() == null) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        String token = (String) accessor
                .getSessionAttributes()
                .get("JWT_TOKEN");

        try {

            if (token == null ||
                    blockedTokenRepository.existsByToken(token)) {

                throw new AccessDeniedException(
                        "Session expired"
                );
            }

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(
                            accessor.getUser().getName()
                    );

            if (!jwtService.isValid(token, userDetails)) {

                throw new AccessDeniedException(
                        "Session expired"
                );
            }

        } catch (RuntimeException e) {

            throw new AccessDeniedException(
                    "Invalid or expired session"
            );
        }
    }

    private void authorizeDestination(
            StompHeaderAccessor accessor,
            StompCommand command) {

        String destination = accessor.getDestination();

        String prefix = StompCommand.SEND.equals(command)
                ? "/app/chat/"
                : "/user/queue/chat/";

        if (destination == null ||
                !destination.startsWith(prefix)) {

            throw new AccessDeniedException(
                    "Destination not allowed"
            );
        }

        Integer conversationId;

        try {

            conversationId = Integer.parseInt(
                    destination.substring(prefix.length())
            );

        } catch (NumberFormatException e) {

            throw new AccessDeniedException(
                    "Invalid conversation"
            );
        }

        String username = accessor.getUser().getName();

        var user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new AccessDeniedException("User not found")
                );

        conversationRepository
                .findByIdAndUserEntityId(
                        conversationId,
                        user.getId()
                )
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Conversation access denied"
                        )
                );
    }
}