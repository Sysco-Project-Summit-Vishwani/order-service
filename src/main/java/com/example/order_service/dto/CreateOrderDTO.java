package com.example.order_service.dto;
import com.example.order_service.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.Instant;
public record CreateOrderDTO(@NotEmpty @Size(max=100) List<@NotNull @Valid OrderItemRequestDTO> items) {
}
