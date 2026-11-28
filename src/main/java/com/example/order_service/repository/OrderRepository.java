package com.example.order_service.repository;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.model.*;
import com.example.order_service.service.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface OrderRepository extends JpaRepository<Order,UUID> {
    Optional<Order> findByUserIdAndIdempotencyKey(String userId,String key);
    List<Order> findByUserIdOrderByCreatedAtDesc(String userId);
    List<Order> findByStatusIn(Collection<OrderStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PurchaseOrder o where o.id = :id")
    Optional<Order> lockById(UUID id);
}
