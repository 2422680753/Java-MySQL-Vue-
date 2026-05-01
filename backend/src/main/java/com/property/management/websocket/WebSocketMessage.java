package com.property.management.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketMessage<T> {
    
    private String type;
    private T data;
    private LocalDateTime timestamp;
    private String message;

    public static <T> WebSocketMessage<T> create(String type, T data, String message) {
        return new WebSocketMessage<>(type, data, LocalDateTime.now(), message);
    }

    public static <T> WebSocketMessage<T> repairStatusUpdate(T data) {
        return create(WebSocketMessageType.REPAIR_STATUS_UPDATE.name(), data, "报修单状态更新");
    }

    public static <T> WebSocketMessage<T> workOrderAssigned(T data) {
        return create(WebSocketMessageType.WORK_ORDER_ASSIGNED.name(), data, "工单已分配");
    }

    public static <T> WebSocketMessage<T> workOrderProgress(T data) {
        return create(WebSocketMessageType.WORK_ORDER_PROGRESS.name(), data, "工单进度更新");
    }

    public static <T> WebSocketMessage<T> paymentCompleted(T data) {
        return create(WebSocketMessageType.PAYMENT_COMPLETED.name(), data, "缴费完成");
    }

    public static <T> WebSocketMessage<T> notification(T data, String message) {
        return create(WebSocketMessageType.NOTIFICATION.name(), data, message);
    }
}
