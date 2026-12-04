package com.college.inventory.repository;

import com.college.inventory.entity.StockTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {
    @EntityGraph(attributePaths = "product")
    List<StockTransaction> findTop100ByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "product")
    List<StockTransaction> findByProductIdOrderByCreatedAtDesc(Long productId);
}
