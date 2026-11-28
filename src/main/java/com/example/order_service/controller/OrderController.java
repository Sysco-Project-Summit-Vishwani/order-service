package com.example.order_service.controller;
import com.example.order_service.client.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.model.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.beans.factory.annotation.Value;
import jakarta.validation.Valid;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
@RestController
public class OrderController extends AbstractController {
    private final OrderService service;
    private final String secret;
    public OrderController(OrderService service,@Value("${order.internal-key:}") String secret) {
        this.service=service;
        this.secret=secret;
    }
    private void auth(String key,String user) {
        if(secret.isBlank()||key==null||!MessageDigest.isEqual(secret.getBytes(StandardCharsets.UTF_8),key.getBytes(StandardCharsets.UTF_8))||user==null||user.isBlank())throw new OrderException(HttpStatus.UNAUTHORIZED,"Unauthorized internal request");
    }
    private void admin(String role) {
        if(!"Admin".equals(role))throw new OrderException(HttpStatus.FORBIDDEN,"Admin required");
    }
    @PostMapping
    public ResponseEntity<OrderDTO> create(@RequestHeader("X-Internal-Key") String k,@RequestHeader("X-User-Id") String u,@RequestHeader("Idempotency-Key") String idem,@Valid @RequestBody CreateOrderDTO body) {
        auth(k,u);
        var v=service.create(u,idem,body);
        return ResponseEntity.status(v.status()==OrderStatus.CONFIRMED?201:v.status()==OrderStatus.CANCELLED?409:202).body(v);
    }
    @GetMapping
    public List<OrderDTO> list(@RequestHeader("X-Internal-Key") String k,@RequestHeader("X-User-Id") String u) {
        auth(k,u);
        return service.list(u);
    }
    @GetMapping("/{id}")
    public OrderDTO get(@RequestHeader("X-Internal-Key") String k,@RequestHeader("X-User-Id") String u,@PathVariable UUID id) {
        auth(k,u);
        return service.get(id,u);
    }
    @PostMapping("/{id}/cancel")
    public OrderDTO cancel(@RequestHeader("X-Internal-Key") String k,@RequestHeader("X-User-Id") String u,@PathVariable UUID id) {
        auth(k,u);
        return service.cancel(id,u);
    }
    @GetMapping("/admin")
    public List<OrderDTO> all(@RequestHeader("X-Internal-Key") String k,@RequestHeader("X-User-Id") String u,@RequestHeader("X-Role") String role) {
        auth(k,u);
        admin(role);
        return service.all();
    }
    @PostMapping("/{id}/complete")
    public OrderDTO complete(@RequestHeader("X-Internal-Key") String k,@RequestHeader("X-User-Id") String u,@RequestHeader("X-Role") String role,@PathVariable UUID id) {
        auth(k,u);
        admin(role);
        return service.complete(id);
    }
}
