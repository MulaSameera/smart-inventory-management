package com.college.inventory.repository;

import com.college.inventory.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(String name, String category);

    @Query("select count(p) from Product p where p.quantity <= p.lowStockThreshold")
    long countLowStockProducts();

    List<Product> findByQuantityLessThanEqualOrderByQuantityAsc(int threshold);
}
