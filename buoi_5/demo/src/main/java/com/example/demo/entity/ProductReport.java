package com.example.demo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_reports")
public class ProductReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "order_report_id")
    private Long orderReportId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "total_sold", nullable = false)
    private Integer totalSold = 0;

    @Column(name = "revenue", precision = 10, scale = 2)
    private BigDecimal revenue = BigDecimal.ZERO;

    @Column(name = "cost", precision = 10, scale = 2)
    private BigDecimal cost = BigDecimal.ZERO;

    @Column(name = "profit", precision = 10, scale = 2)
    private BigDecimal profit = BigDecimal.ZERO;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public ProductReport() {
    }

    public ProductReport(Long orderReportId, Long productId, Integer totalSold, BigDecimal revenue, BigDecimal cost) {
        this.orderReportId = orderReportId;
        this.productId = productId;
        this.totalSold = totalSold != null ? totalSold : 0;
        this.revenue = revenue != null ? revenue : BigDecimal.ZERO;
        this.cost = cost != null ? cost : BigDecimal.ZERO;
        this.profit = this.revenue.subtract(this.cost);
    }

    public ProductReport(Long orderReportId, Long productId, Integer totalSold, BigDecimal revenue, BigDecimal cost, BigDecimal profit) {
        this.orderReportId = orderReportId;
        this.productId = productId;
        this.totalSold = totalSold != null ? totalSold : 0;
        this.revenue = revenue != null ? revenue : BigDecimal.ZERO;
        this.cost = cost != null ? cost : BigDecimal.ZERO;
        this.profit = profit != null ? profit : this.revenue.subtract(this.cost);
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        if (this.updatedAt == null) {
            this.updatedAt = now;
        }
        calculateProfit();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        calculateProfit();
    }

    public void calculateProfit() {
        if (this.revenue != null && this.cost != null) {
            this.profit = this.revenue.subtract(this.cost);
        } else if (this.profit == null) {
            this.profit = BigDecimal.ZERO;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderReportId() {
        return orderReportId;
    }

    public void setOrderReportId(Long orderReportId) {
        this.orderReportId = orderReportId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getTotalSold() {
        return totalSold;
    }

    public void setTotalSold(Integer totalSold) {
        this.totalSold = totalSold;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public void setRevenue(BigDecimal revenue) {
        this.revenue = revenue;
        calculateProfit();
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
        calculateProfit();
    }

    public BigDecimal getProfit() {
        return profit;
    }

    public void setProfit(BigDecimal profit) {
        this.profit = profit;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

