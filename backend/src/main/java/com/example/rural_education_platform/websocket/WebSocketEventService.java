package com.example.rural_education_platform.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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

    public void emitDashboardRefresh(Collection<Integer> userIds) {
        emitDashboardRefresh(userIds, List.of());
    }

    public void emitDashboardRefresh(Collection<Integer> userIds, Collection<String> scopes) {
        for (Integer userId : userIds) {
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(userId),
                    "/queue/events",
                    scopes == null || scopes.isEmpty()
                            ? Map.of("event", "dashboard:refresh")
                            : Map.of(
                                    "event", "dashboard:refresh",
                                    "scopes", scopes.stream().filter(Objects::nonNull).toList()));
        }
    }
}
