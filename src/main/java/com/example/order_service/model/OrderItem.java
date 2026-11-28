package com.example.order_service.model;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Embeddable @lombok.Getter @lombok.Setter public class OrderItem {
    private Long productId;
    private String productName;
    @Column(precision=19,scale=2)
    private BigDecimal unitPrice;
    private int quantity;
    @Column(precision=19,scale=2)
    private BigDecimal subtotal;
    protected OrderItem() {
    }
    public OrderItem(Long id,String name,BigDecimal price,int qty) {
        productId=id;
        productName=name;
        unitPrice=price;
        quantity=qty;
        subtotal=price.multiply(BigDecimal.valueOf(qty));
    }
}
