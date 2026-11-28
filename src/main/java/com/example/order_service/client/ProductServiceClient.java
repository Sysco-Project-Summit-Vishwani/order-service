package com.example.order_service.client;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.model.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.time.Duration;
import java.util.*;
@Component
public class ProductServiceClient {
    private final RestClient http;
    private static final String STOCK="/internal/v1/stock/reservations";
    public ProductServiceClient(@Value("${product.base-url}") String url) {
        var f=new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(Duration.ofSeconds(2));
        f.setReadTimeout(Duration.ofSeconds(5));
        http=RestClient.builder().baseUrl(url).requestFactory(f).build();
    }
    public ProductDTO product(Long id) {
        return http.get().uri("/api/v1/products/{id}",id).retrieve().body(ProductDTO.class);
    }
    public StockReservationDTO reserve(String ref,List<OrderItemRequestDTO> items) {
        return http.post().uri(STOCK).body(new StockReservationRequestDTO(ref,items)).retrieve().body(StockReservationDTO.class);
    }
    public StockReservationDTO get(String ref) {
        return http.get().uri(STOCK+"/{ref}",ref).retrieve().body(StockReservationDTO.class);
    }
    public StockReservationDTO confirm(String ref) {
        return http.post().uri(STOCK+"/{ref}/confirm",ref).retrieve().body(StockReservationDTO.class);
    }
    public StockReservationDTO release(String ref) {
        return http.post().uri(STOCK+"/{ref}/release",ref).retrieve().body(StockReservationDTO.class);
    }
}
