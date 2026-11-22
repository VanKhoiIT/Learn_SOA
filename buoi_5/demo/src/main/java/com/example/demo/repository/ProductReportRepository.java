package com.example.demo.repository;

import com.example.demo.entity.ProductReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductReportRepository extends JpaRepository<ProductReport, Long> {

    List<ProductReport> findByProductId(Long productId);

    Optional<ProductReport> findFirstByProductIdOrderByCreatedAtDesc(Long productId);

    List<ProductReport> findByOrderReportId(Long orderReportId);

    List<ProductReport> findAllByOrderByCreatedAtDesc();
}

