package com.example.order_service.dto;
import com.example.order_service.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.Instant;
public record OrderDTO(UUID id, String userId, OrderStatus status, BigDecimal totalAmount, String currency, String reservationRef, String failureReason, Instant createdAt, Instant updatedAt, List<OrderItem> items) {
    public static OrderDTO of(Order o) {
        return new OrderDTO(o.getId(),o.getUserId(),o.getStatus(),o.getTotalAmount(),o.getCurrency(),o.getReservationRef(),o.getFailureReason(),o.getCreatedAt(),o.getUpdatedAt(),List.copyOf(o.getItems()));
    }
}
