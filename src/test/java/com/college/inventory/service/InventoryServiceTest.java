package com.college.inventory.service;

import com.college.inventory.dto.ProductRequest;
import com.college.inventory.dto.StockRequest;
import com.college.inventory.entity.Product;
import com.college.inventory.repository.ProductRepository;
import com.college.inventory.repository.StockTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock ProductRepository products;
    @Mock StockTransactionRepository transactions;
    @InjectMocks InventoryService service;
    private Product product;

    @BeforeEach void setUp() {
        product = new Product();
        product.setName("Keyboard");
        product.setCategory("Electronics");
        product.setPrice(new BigDecimal("1200.00"));
        product.setQuantity(8);
        product.setLowStockThreshold(5);
    }

    @Test void createsProductWithRequestedDetails() {
        ProductRequest request = new ProductRequest("Mouse", "Electronics", new BigDecimal("500"), 12, 4);
        when(products.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        Product created = service.create(request);
        assertEquals("Mouse", created.getName());
        assertEquals(12, created.getQuantity());
    }

    @Test void increasesStockAndRecordsTransaction() {
        when(products.findById(1L)).thenReturn(Optional.of(product));
        when(products.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        Product updated = service.changeStock(1L, new StockRequest(5, "Restock"), true);
        assertEquals(13, updated.getQuantity());
        verify(transactions).save(any());
    }

    @Test void rejectsStockOutThatWouldMakeQuantityNegative() {
        when(products.findById(1L)).thenReturn(Optional.of(product));
        assertThrows(IllegalArgumentException.class,
                () -> service.changeStock(1L, new StockRequest(9, "Issue"), false));
        assertEquals(8, product.getQuantity());
        verify(products, never()).save(any());
    }

    @Test void identifiesLowStockUsingProductThreshold() {
        product.setQuantity(3);
        when(products.findAll()).thenReturn(java.util.List.of(product));
        assertEquals(1, service.getLowStockProducts().size());
    }
}
