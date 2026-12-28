package com.example.demo.dto;

import java.math.BigDecimal;

public class OrderReportRequest {

    private Long orderId;
    private BigDecimal totalRevenue;
    private BigDecimal totalCost;
    private BigDecimal costRate; // Ty le gia von tuy chon (vi du: 0.7 cho 70%)
    private Boolean createProductReports; // null/true preserves Buoi 5 behavior
    private Boolean generateAll; // Neu true, tu dong tao bao cao cho tat ca don hang

    public OrderReportRequest() {
    }

    public OrderReportRequest(Long orderId) {
        this.orderId = orderId;
    }

    public OrderReportRequest(Long orderId, BigDecimal totalRevenue, BigDecimal totalCost) {
        this.orderId = orderId;
        this.totalRevenue = totalRevenue;
        this.totalCost = totalCost;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(BigDecimal totalCost) {
        this.totalCost = totalCost;
    }

    public BigDecimal getCostRate() {
        return costRate;
    }

    public void setCostRate(BigDecimal costRate) {
        this.costRate = costRate;
    }

    public Boolean getGenerateAll() {
        return generateAll;
    }

    public void setGenerateAll(Boolean generateAll) {
        this.generateAll = generateAll;
    }
    public Boolean getCreateProductReports() { return createProductReports; }
    public void setCreateProductReports(Boolean createProductReports) { this.createProductReports = createProductReports; }
}
