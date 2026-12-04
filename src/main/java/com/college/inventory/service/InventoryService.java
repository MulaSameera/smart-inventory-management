package com.college.inventory.service;

import com.college.inventory.dto.ProductRequest;
import com.college.inventory.dto.StockRequest;
import com.college.inventory.entity.Product;
import com.college.inventory.entity.StockTransaction;
import com.college.inventory.repository.ProductRepository;
import com.college.inventory.repository.StockTransactionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class InventoryService {
    private final ProductRepository products;
    private final StockTransactionRepository transactions;

    public InventoryService(ProductRepository products, StockTransactionRepository transactions) {
        this.products = products;
        this.transactions = transactions;
    }

    public List<Product> getProducts(String search) {
        if (search == null || search.isBlank()) return products.findAll();
        String term = search.trim();
        if (term.matches("\\d+")) {
            Long id = Long.valueOf(term);
            return products.findById(id).map(List::of).orElseGet(() ->
                    products.findByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(term, term));
        }
        return products.findByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(term, term);
    }

    @Transactional
    public Product create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        Product saved = products.save(product);
        if (saved.getQuantity() > 0) {
            record(saved, "IN", saved.getQuantity(), saved.getQuantity(), "Opening stock");
        }
        return saved;
    }

    @Transactional
    public Product update(Long id, ProductRequest request) {
        Product product = getProduct(id);
        int previousQuantity = product.getQuantity();
        apply(product, request);
        Product saved = products.save(product);
        if (previousQuantity != saved.getQuantity()) {
            int difference = Math.abs(saved.getQuantity() - previousQuantity);
            record(saved, saved.getQuantity() > previousQuantity ? "IN" : "OUT",
                    difference, saved.getQuantity(), "Quantity adjusted during product edit");
        }
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Product product = getProduct(id);
        // Keep transaction history consistent: remove dependent history before deleting product.
        transactions.deleteAll(transactions.findByProductIdOrderByCreatedAtDesc(id));
        products.delete(product);
    }

    @Transactional
    public Product changeStock(Long id, StockRequest request, boolean increase) {
        Product product = getProduct(id);
        int amount = request.quantity();
        int updated = increase ? product.getQuantity() + amount : product.getQuantity() - amount;
        if (updated < 0) {
            throw new IllegalArgumentException("Insufficient stock. Available quantity: " + product.getQuantity());
        }
        product.setQuantity(updated);
        Product saved = products.save(product);
        record(saved, increase ? "IN" : "OUT", amount, updated,
                request.note() == null || request.note().isBlank() ? "Manual stock update" : request.note());
        return saved;
    }

    public List<StockTransaction> getTransactions(Long productId) {
        return productId == null ? transactions.findTop100ByOrderByCreatedAtDesc()
                : transactions.findByProductIdOrderByCreatedAtDesc(productId);
    }

    public DashboardStats getDashboardStats() {
        List<Product> all = products.findAll();
        long totalProducts = all.size();
        long totalQuantity = all.stream().mapToLong(Product::getQuantity).sum();
        long lowStock = all.stream().filter(p -> p.getQuantity() <= p.getLowStockThreshold()).count();
        BigDecimal totalValue = all.stream()
                .map(p -> p.getPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardStats(totalProducts, totalQuantity, lowStock, totalValue);
    }

    public List<Product> getLowStockProducts() {
        return products.findAll().stream()
                .filter(p -> p.getQuantity() <= p.getLowStockThreshold()).toList();
    }

    private Product getProduct(Long id) {
        return products.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Product not found with ID: " + id));
    }

    private void apply(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setCategory(request.category().trim());
        product.setPrice(request.price());
        product.setQuantity(request.quantity());
        product.setLowStockThreshold(request.lowStockThreshold());
    }

    private void record(Product product, String type, int changed, int after, String note) {
        StockTransaction tx = new StockTransaction();
        tx.setProduct(product);
        tx.setTransactionType(type);
        tx.setQuantityChanged(changed);
        tx.setQuantityAfter(after);
        tx.setNote(note);
        transactions.save(tx);
    }

    public record DashboardStats(long totalProducts, long totalStockQuantity,
                                 long lowStockProducts, BigDecimal totalInventoryValue) {}
}
