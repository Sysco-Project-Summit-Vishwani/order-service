package com.example.order_service.model;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
import jakarta.persistence.*;
import java.util.*;
import java.time.*;
import java.math.*;
@Entity(name="PurchaseOrder")
@Table(name="orders",uniqueConstraints=@UniqueConstraint(columnNames={"user_id","idempotency_key"}))
@lombok.Getter
@lombok.Setter
public class Order {
    @Id private UUID id;
    @Column(name="user_id",nullable=false)
    private String userId;
    @Column(name="idempotency_key",nullable=false,length=128)
    private String idempotencyKey;
    @Column(nullable=false,length=4096)
    private String fingerprint;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;
    @Column(precision=19,scale=2)
    private BigDecimal totalAmount;
    private String currency="LKR";
    private String reservationRef;
    private String failureReason;
    private Instant createdAt;
    private Instant updatedAt;
    @Version
    private Long version;
    @ElementCollection(fetch=FetchType.EAGER)
    @CollectionTable(name="order_items",joinColumns=@JoinColumn(name="order_id"))
    @OrderColumn(name="line_number")
    private List<OrderItem> items=new ArrayList<>();
    public Order() {
    }
    @PrePersist @PreUpdate void touch() {
        updatedAt=Instant.now();
        if(createdAt==null)createdAt=updatedAt;
    }
}
