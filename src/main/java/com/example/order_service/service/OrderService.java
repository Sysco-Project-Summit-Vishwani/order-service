package com.example.order_service.service;
import com.example.order_service.dto.*;
import java.util.List;
import java.util.UUID;
public interface OrderService {
    OrderDTO create(String user, String key, CreateOrderDTO request);
    OrderDTO advance(UUID id);
    OrderDTO get(UUID id, String user);
    List<OrderDTO> list(String user);
    List<OrderDTO> all();
    OrderDTO cancel(UUID id, String user);
    OrderDTO complete(UUID id);
}
