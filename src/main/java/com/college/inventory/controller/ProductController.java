package com.college.inventory.controller;

import com.college.inventory.dto.ProductRequest;
import com.college.inventory.dto.StockRequest;
import com.college.inventory.entity.Product;
import com.college.inventory.entity.StockTransaction;
import com.college.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProductController {
    private final InventoryService service;

    public ProductController(InventoryService service) { this.service = service; }

    @GetMapping("/products")
    public List<Product> products(@RequestParam(required = false) String search) {
        return service.getProducts(search);
    }

    @PostMapping("/products")
    public Product create(@Valid @RequestBody ProductRequest request) {
        return service.create(request);
    }

    @PutMapping("/products/{id}")
    public Product update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/products/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        service.delete(id);
        return Map.of("message", "Product deleted successfully");
    }

    @PostMapping("/products/{id}/stock/in")
    public Product stockIn(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        return service.changeStock(id, request, true);
    }

    @PostMapping("/products/{id}/stock/out")
    public Product stockOut(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        return service.changeStock(id, request, false);
    }

    @GetMapping("/transactions")
    public List<StockTransaction> transactions(@RequestParam(required = false) Long productId) {
        return service.getTransactions(productId);
    }

    @GetMapping("/dashboard")
    public InventoryService.DashboardStats dashboard() {
        return service.getDashboardStats();
    }

    @GetMapping("/products/low-stock")
    public List<Product> lowStock() {
        return service.getLowStockProducts();
    }
}
