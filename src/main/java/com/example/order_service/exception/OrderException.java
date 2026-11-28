package com.example.order_service.exception;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.model.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
import org.springframework.http.HttpStatus;
public class OrderException extends RuntimeException {
    public final HttpStatus status;
    public OrderException(HttpStatus s,String m) {
        super(m);
        status=s;
    }
}
