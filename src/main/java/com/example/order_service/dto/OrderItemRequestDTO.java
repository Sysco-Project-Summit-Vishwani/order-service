package com.example.order_service.dto;
import com.example.order_service.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.Instant;
public record OrderItemRequestDTO(
        @NotNull @Positive Long productId, @NotNull @Min(1) @Max(99) Integer quantity) {
}
