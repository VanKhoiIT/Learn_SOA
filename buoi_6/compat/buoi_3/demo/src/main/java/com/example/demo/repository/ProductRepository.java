package com.example.demo.repository;

import com.example.demo.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.quantity=:quantity, p.updatedAt=CURRENT_TIMESTAMP where p.id=:id and p.quantity=:expected")
    int updateStockIfExpected(@Param("id") Long id,@Param("expected") Integer expected,@Param("quantity") Integer quantity);

    List<Product> findByNameContainingIgnoreCase(String keyword);
}
