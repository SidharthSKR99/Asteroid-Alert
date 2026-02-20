package com.asteroid.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WebSocketService {

    private final SimpMessagingTemplate messagingTemplate;

    // ---- Org-scoped topics -----------------------------------------------

    public void sendAlert(UUID orgId, Object alert) {
        messagingTemplate.convertAndSend("/topic/org/" + orgId + "/alerts", alert);
    }

    public void sendThreatScore(UUID orgId, Object score) {
        messagingTemplate.convertAndSend("/topic/org/" + orgId + "/threat-scores", score);
    }

    public void sendPositionUpdate(UUID orgId, Object positionEvent) {
        messagingTemplate.convertAndSend("/topic/org/" + orgId + "/position-updates", positionEvent);
    }

    // ---- Global topics (backward compatibility) --------------------------

    public void sendGlobalAlert(Object alert) {
        messagingTemplate.convertAndSend("/topic/alerts", alert);
    }

    public void sendGlobalPositionUpdate(Object positionEvent) {
        messagingTemplate.convertAndSend("/topic/position-updates", positionEvent);
    }
}
