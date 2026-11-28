package com.example.order_service.service;
import com.example.order_service.client.*;
import com.example.order_service.controller.*;
import com.example.order_service.dto.*;
import com.example.order_service.exception.*;
import com.example.order_service.model.*;
import com.example.order_service.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.slf4j.*;
import java.util.*;
import java.math.*;
@Service public class OrderServiceImpl implements OrderService {
    private final OrderRepository repo;
    private final ProductServiceClient products;
    private final TransactionTemplate tx;
    private final boolean failPayment,recovery;
    private static final Logger log=LoggerFactory.getLogger(OrderService.class);
    public OrderServiceImpl(OrderRepository repo,ProductServiceClient products,TransactionTemplate tx,@Value("${order.payment.fail:false}") boolean failPayment,@Value("${order.recovery.enabled:true}") boolean recovery) {
        this.repo=repo;
        this.products=products;
        this.tx=tx;
        this.failPayment=failPayment;
        this.recovery=recovery;
    }
    private OrderException error(HttpStatus s,String m) {
        return new OrderException(s,m);
    }
    private Order locked(UUID id) {
        return repo.lockById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Order not found"));
    }
    private void owner(Order o,String user) {
        if(!o.getUserId().equals(user))throw error(HttpStatus.NOT_FOUND,"Order not found");
    }
    public OrderDTO create(String user,String key,CreateOrderDTO request) {
        if(key==null||key.isBlank()||key.length()>128)throw error(HttpStatus.BAD_REQUEST,"Idempotency-Key required (max 128 characters)");
        var merged=new TreeMap<Long,Integer>();
        for(var i:request.items()) {
            int q=merged.merge(i.productId(),i.quantity(),Integer::sum);
            if(q>99)throw error(HttpStatus.BAD_REQUEST,"Quantity exceeds 99");
        }
        String fingerprint=merged.toString();
        var existing=repo.findByUserIdAndIdempotencyKey(user,key);
        Order o;
        if(existing.isPresent())o=existing.get();
        else {
            var candidate=new Order();
            candidate.setId(UUID.randomUUID());
            candidate.setUserId(user);
            candidate.setIdempotencyKey(key);
            candidate.setFingerprint(fingerprint);
            candidate.setReservationRef(candidate.getId().toString());
            candidate.setStatus(OrderStatus.PENDING);
            candidate.setTotalAmount(BigDecimal.ZERO);
            for(var entry:merged.entrySet()) {
                ProductDTO p;
                try {
                    p=products.product(entry.getKey());
                }
                catch(RestClientResponseException e) {
                    if(e.getStatusCode().value()==404)throw error(HttpStatus.BAD_REQUEST,"Unknown product");
                    throw error(HttpStatus.BAD_GATEWAY,"Product lookup failed");
                }
                catch(RestClientException e) {
                    throw error(HttpStatus.SERVICE_UNAVAILABLE,"Product service unavailable");
                }
                if(p==null||p.price()==null||p.price().signum()<0)throw error(HttpStatus.BAD_GATEWAY,"Invalid product price");
                var item=new OrderItem(entry.getKey(),p.name(),p.price().setScale(2,RoundingMode.HALF_UP),entry.getValue());
                candidate.getItems().add(item);
                candidate.setTotalAmount(candidate.getTotalAmount().add(item.getSubtotal()));
            }
            try {
                o=repo.saveAndFlush(candidate);
            }
            catch(DataIntegrityViolationException e) {
                o=repo.findByUserIdAndIdempotencyKey(user,key).orElseThrow(()->e);
            }
        }
        if(!o.getFingerprint().equals(fingerprint))throw error(HttpStatus.CONFLICT,"Idempotency key reused with different items");
        return advance(o.getId());
    }
    // Each step commits separately. A database row lock serializes workers across instances.
    // Remote calls are bounded; their idempotent reservation reference permits replay after a crash.
    public OrderDTO advance(UUID id) {
        for(int i=0;i<5;i++) {
            OrderDTO v=tx.execute(s->step(locked(id)));
            if(v.status()==OrderStatus.CONFIRMED||v.status()==OrderStatus.COMPLETED||v.status()==OrderStatus.CANCELLED)return v;
        }
        return getInternal(id);
    }
    private OrderDTO step(Order o) {
        try {
            switch(o.getStatus()) {
                case PENDING -> {
                    var items=o.getItems().stream().map(i->new OrderItemRequestDTO(i.getProductId(),i.getQuantity())).toList();
                    var r=products.reserve(o.getReservationRef(),items);
                    if("RESERVED".equals(r.status())||"CONFIRMED".equals(r.status()))o.setStatus(OrderStatus.STOCK_RESERVED);
                    else {
                        o.setFailureReason("Reservation unavailable");
                        o.setStatus(OrderStatus.CANCEL_PENDING);
                    }
                }
                case STOCK_RESERVED -> o.setStatus(OrderStatus.PAYMENT_PENDING);
                case PAYMENT_PENDING -> {
                    if(failPayment) {
                        o.setFailureReason("Simulated payment failed");
                        o.setStatus(OrderStatus.CANCEL_PENDING);
                    }
                    else {
                        var r=products.confirm(o.getReservationRef());
                        if("CONFIRMED".equals(r.status()))o.setStatus(OrderStatus.CONFIRMED);
                        else {
                            o.setFailureReason("Reservation expired");
                            o.setStatus(OrderStatus.CANCEL_PENDING);
                        }
                    }
                }
                case CANCEL_PENDING -> {
                    try {
                        var r=products.release(o.getReservationRef());
                        if("RELEASED".equals(r.status()))o.setStatus(OrderStatus.CANCELLED);
                    }
                    catch(RestClientResponseException e) {
                        if(e.getStatusCode().value()==404)o.setStatus(OrderStatus.CANCELLED);
                        else throw e;
                    }
                }
                default -> {
                }
            }
        }
        catch(RestClientResponseException e) {
            int code=e.getStatusCode().value();
            if((o.getStatus()==OrderStatus.PENDING||o.getStatus()==OrderStatus.PAYMENT_PENDING)&&(code==400||code==404||code==409||code==422)) {
                o.setFailureReason("Stock reservation rejected");
                o.setStatus(OrderStatus.CANCEL_PENDING);
            }
            else log.warn("Order {} upstream status {}",o.getId(),code);
        }
        catch(RestClientException e) {
            log.warn("Order {} upstream unavailable",o.getId());
        }
        repo.saveAndFlush(o);
        return OrderDTO.of(o);
    }
    private OrderDTO getInternal(UUID id) {
        return OrderDTO.of(repo.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Order not found")));
    }
    public OrderDTO get(UUID id,String user) {
        var o=repo.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Order not found"));
        owner(o,user);
        return OrderDTO.of(o);
    }
    public List<OrderDTO> list(String user) {
        return repo.findByUserIdOrderByCreatedAtDesc(user).stream().map(OrderDTO::of).toList();
    }
    public List<OrderDTO> all() {
        return repo.findAll().stream().map(OrderDTO::of).toList();
    }
    public OrderDTO cancel(UUID id,String user) {
        tx.executeWithoutResult(s->{var o=locked(id);owner(o,user);if(o.getStatus()==OrderStatus.COMPLETED)throw error(HttpStatus.CONFLICT,"Completed order cannot be cancelled");if(o.getStatus()!=OrderStatus.CANCELLED){o.setStatus(OrderStatus.CANCEL_PENDING);o.setFailureReason("Customer cancellation");}});
        return advance(id);
    }
    public OrderDTO complete(UUID id) {
        return tx.execute(s->{var o=locked(id);if(o.getStatus()!=OrderStatus.CONFIRMED&&o.getStatus()!=OrderStatus.COMPLETED)throw error(HttpStatus.CONFLICT,"Order is not confirmed");o.setStatus(OrderStatus.COMPLETED);return OrderDTO.of(o);});
    }
    @Scheduled(fixedDelay=15000) public void recover() {
        if(!recovery)return;
        for(var o:repo.findByStatusIn(List.of(OrderStatus.PENDING,OrderStatus.STOCK_RESERVED,OrderStatus.PAYMENT_PENDING,OrderStatus.CANCEL_PENDING)))try {
            advance(o.getId());
        }
        catch(RuntimeException e) {
            log.warn("Recovery failed for {}",o.getId(),e);
        }
    }
}
