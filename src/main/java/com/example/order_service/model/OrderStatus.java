package com.example.order_service.model;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
public enum OrderStatus {
    PENDING,
    STOCK_RESERVED,
    PAYMENT_PENDING,
    CONFIRMED,
    COMPLETED,
    CANCEL_PENDING,
    CANCELLED
}
