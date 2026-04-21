package com.example.rural_education_platform.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WebSocketEventService {

    private final SimpMessagingTemplate messagingTemplate;

    public void emitChatRefresh(List<Integer> userIds) {
        for (Integer userId : userIds) {
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(userId),
                    "/queue/chat",
                    Map.of("event", "chat:refresh"));
        }
    }

    public void emitChatMessage(List<Integer> userIds, Map<String, Object> message) {
        for (Integer userId : userIds) {
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(userId),
                    "/queue/chat",
                    Map.of("event", "chat:message", "data", message));
        }
    }
}
