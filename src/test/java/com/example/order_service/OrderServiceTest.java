package com.example.order_service;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.model.*;
import com.example.order_service.repository.*;
import com.example.order_service.service.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.*;
import java.math.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest class OrderServiceTest {
    @Autowired OrderService service;
    @Autowired OrderRepository repo;
    @MockBean ProductServiceClient products;
    @BeforeEach void setup() {
        repo.deleteAll();
        when(products.product(1L)).thenReturn(new ProductDTO(1L,"Rice",new BigDecimal("12.50")));
        when(products.reserve(anyString(),anyList())).thenAnswer(a->new StockReservationDTO(a.getArgument(0),"RESERVED",null,a.getArgument(1)));
        when(products.confirm(anyString())).thenAnswer(a->new StockReservationDTO(a.getArgument(0),"CONFIRMED",null,List.of()));
        when(products.release(anyString())).thenAnswer(a->new StockReservationDTO(a.getArgument(0),"RELEASED",null,List.of()));
    }
    CreateOrderDTO request(int qty) {
        return new CreateOrderDTO(List.of(new OrderItemRequestDTO(1L,qty)));
    }
    @Test void checkoutAndReplay() {
        var a=service.create("u","key",request(2));
        var b=service.create("u","key",request(2));
        assertEquals(OrderStatus.CONFIRMED,a.status());
        assertEquals(new BigDecimal("25.00"),a.totalAmount());
        assertEquals(a.id(),b.id());
        assertEquals(1,repo.count());
        verify(products,times(1)).reserve(anyString(),anyList());
    }
    @Test void conflictingReplay() {
        service.create("u","key",request(2));
        assertThrows(OrderException.class,()->service.create("u","key",request(3)));
    }
    @Test void ownershipAndCancellation() {
        var a=service.create("u","key",request(2));
        assertThrows(OrderException.class,()->service.get(a.id(),"other"));
        assertEquals(OrderStatus.CANCELLED,service.cancel(a.id(),"u").status());
        service.cancel(a.id(),"u");
        verify(products,times(1)).release(anyString());
    }
    @Test void complete() {
        var a=service.create("u","key",request(1));
        assertEquals(OrderStatus.COMPLETED,service.complete(a.id()).status());
        assertThrows(OrderException.class,()->service.cancel(a.id(),"u"));
    }
    @Test void unavailableThenRecover() {
        when(products.reserve(anyString(),anyList())).thenThrow(new org.springframework.web.client.ResourceAccessException("offline"));
        var a=service.create("u","key",request(1));
        assertEquals(OrderStatus.PENDING,a.status());
        doAnswer(x->new StockReservationDTO(x.getArgument(0),"RESERVED",null,List.of())).when(products).reserve(anyString(),anyList());
        assertEquals(OrderStatus.CONFIRMED,service.advance(a.id()).status());
    }
}
