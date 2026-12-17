package kotsura.sport_store.orders.api;

import kotsura.sport_store.orders.api.dto.OrderDto;
import kotsura.sport_store.orders.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/order")
public class OrderController {

        private final OrderService orderService;

        public static final Logger log = LoggerFactory.getLogger(OrderController.class);
        public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("{id}")
    public ResponseEntity<OrderDto> GetOrderByID(
            @PathVariable("id") Long ID
    ) {
        log.info("Log called method GetOrderByID");
        try {
            return ResponseEntity.status(HttpStatus.OK)
                     .body(orderService.GetOrderByID(ID));
        } catch (NoSuchElementException e){
            return ResponseEntity.status(404 ).build();
        }
    }

    @GetMapping()
    public ResponseEntity<List<OrderDto>> GetAllOrders(){
        log.info("Log called method GetAllOrders");
        return ResponseEntity.ok(orderService.findAllOrders());
    }

    @PostMapping
    public ResponseEntity<OrderDto> createNewOrder(@RequestBody OrderDto orderToCreate) {
        log.info("Log called method createNewOrder");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.createNewOrder(orderToCreate));
    }
    @PutMapping("/{id}")
    public ResponseEntity<OrderDto> updateOrder(
            @PathVariable("id") Long id,
            @RequestBody OrderDto orderToUpdate
    ) {
        log.info("Log called method updateOrder");
        var updatedOrder = orderService.updateOrder(id, orderToUpdate);
        return ResponseEntity.ok(updatedOrder);
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderDto> cancelOrder(
            @PathVariable("id") Long id
    ) {
        log.info("Log called method cancelOrder");
        OrderDto canceledOrder = orderService.cancelOrder(id);
        return ResponseEntity.ok(canceledOrder);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<OrderDto> deleteOrder(
            @PathVariable("id") Long id
    ) {
        log.info("Log called method deleteOrder");
        try {
            orderService.deleteOrder(id);
            return ResponseEntity.ok().build();
        } catch (NoSuchElementException e){
            return ResponseEntity.status(404 ).build();
        }
    }
}
