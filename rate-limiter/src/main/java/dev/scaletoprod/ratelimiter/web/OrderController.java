package dev.scaletoprod.ratelimiter.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** A stand-in API so there is something to protect. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @GetMapping
    public List<Order> orders() {
        return List.of(
                new Order("ORD-1001", "PAID", 2499),
                new Order("ORD-1002", "PENDING", 899));
    }

    public record Order(String id, String status, long amountInPaise) {
    }
}
