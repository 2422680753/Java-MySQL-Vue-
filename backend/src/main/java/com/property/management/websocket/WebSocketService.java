package com.property.management.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class WebSocketService {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    public void broadcastToTopic(String destination, Object message) {
        try {
            log.info("Broadcasting to topic {}: {}", destination, message);
            messagingTemplate.convertAndSend(destination, message);
        } catch (Exception e) {
            log.error("Failed to broadcast message to topic: {}", destination, e);
        }
    }

    public void sendToUser(String userId, String destination, Object message) {
        try {
            log.info("Sending to user {} at {}: {}", userId, destination, message);
            messagingTemplate.convertAndSendToUser(userId, destination, message);
        } catch (Exception e) {
            log.error("Failed to send message to user: {}", userId, e);
        }
    }

    public void notifyRepairStatusUpdate(Long repairOrderId, Object data) {
        String destination = "/topic/repair/" + repairOrderId;
        WebSocketMessage<Object> message = WebSocketMessage.repairStatusUpdate(data);
        broadcastToTopic(destination, message);
    }

    public void notifyWorkOrderAssigned(Long workOrderId, Long assignedToUserId, Object data) {
        String topicDestination = "/topic/work-order/" + workOrderId;
        WebSocketMessage<Object> message = WebSocketMessage.workOrderAssigned(data);
        broadcastToTopic(topicDestination, message);
        
        if (assignedToUserId != null) {
            sendToUser(String.valueOf(assignedToUserId), "/queue/work-order", message);
        }
    }

    public void notifyWorkOrderProgress(Long workOrderId, Object data) {
        String destination = "/topic/work-order/" + workOrderId;
        WebSocketMessage<Object> message = WebSocketMessage.workOrderProgress(data);
        broadcastToTopic(destination, message);
    }

    public void notifyPaymentCompleted(Long ownerId, Object data) {
        if (ownerId != null) {
            WebSocketMessage<Object> message = WebSocketMessage.paymentCompleted(data);
            sendToUser(String.valueOf(ownerId), "/queue/payment", message);
        }
    }

    public void sendNotification(String userId, Object data, String messageText) {
        if (userId != null) {
            WebSocketMessage<Object> message = WebSocketMessage.notification(data, messageText);
            sendToUser(userId, "/queue/notification", message);
        }
    }
}
