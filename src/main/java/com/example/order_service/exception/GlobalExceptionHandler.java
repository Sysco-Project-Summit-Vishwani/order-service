package com.example.order_service.exception;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.model.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.util.Map;
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(OrderException.class)
    ResponseEntity<?> order(OrderException e) {
        return ResponseEntity.status(e.status).body(new ApiResponse(e.status.value(), e.getMessage(), null));
    }
    @ExceptionHandler({MethodArgumentNotValidException.class,MissingRequestHeaderException.class,HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class})
    ResponseEntity<?> bad(Exception e) {
        return ResponseEntity.badRequest().body(new ApiResponse(400, "Invalid request", null));
    }
}
