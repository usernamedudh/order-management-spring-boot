package com.example.ordermanagement.controller;

import com.example.ordermanagement.model.Order;
import com.example.ordermanagement.model.Product;
import com.example.ordermanagement.repository.OrderRepository;
import com.example.ordermanagement.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public OrderController(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    @GetMapping
    public List<Order> getAll() {
        return orderRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getById(@PathVariable Long id) {
        Optional<Order> o = orderRepository.findById(id);
        return o.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Order> create(@RequestBody Order order) {
        // persist products first (cascade may handle, but ensure ids)
        List<Product> products = order.getProducts();
        if (products != null && !products.isEmpty()) {
            products = productRepository.saveAll(products);
            order.setProducts(products);
        }
        order.setCreatedAt(OffsetDateTime.now());
        order.setTotalCost(calculateTotal(order));
        Order saved = orderRepository.save(order);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Order> update(@PathVariable Long id, @RequestBody Order update) {
        return orderRepository.findById(id).map(existing -> {
            existing.setProducts(update.getProducts());
            if (existing.getProducts() != null && !existing.getProducts().isEmpty()) {
                productRepository.saveAll(existing.getProducts());
            }
            existing.setTotalCost(calculateTotal(existing));
            Order saved = orderRepository.save(existing);
            return ResponseEntity.ok(saved);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return orderRepository.findById(id).map(o -> {
            orderRepository.deleteById(id);
            return ResponseEntity.noContent().<Void>build();
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    private BigDecimal calculateTotal(Order order) {
        return order.getProducts() == null ? BigDecimal.ZERO :
            order.getProducts().stream()
                .map(Product::getPrice)
                .filter(p -> p != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}