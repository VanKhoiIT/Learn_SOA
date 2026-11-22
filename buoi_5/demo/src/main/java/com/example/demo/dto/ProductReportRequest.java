package com.example.demo.dto;

import java.math.BigDecimal;

public class ProductReportRequest {

    private Long orderReportId;
    private Long productId;
    private Integer totalSold;
    private BigDecimal revenue;
    private BigDecimal cost;
    private BigDecimal unitCost;
    private Boolean generateAll; // Neu true, tu dong tinh toan va tao bao cao cho tat ca san pham

    public ProductReportRequest() {
    }

    public ProductReportRequest(Long productId) {
        this.productId = productId;
    }

    public ProductReportRequest(Long orderReportId, Long productId, Integer totalSold, BigDecimal revenue, BigDecimal cost) {
        this.orderReportId = orderReportId;
        this.productId = productId;
        this.totalSold = totalSold;
        this.revenue = revenue;
        this.cost = cost;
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
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public Boolean getGenerateAll() {
        return generateAll;
    }

    public void setGenerateAll(Boolean generateAll) {
        this.generateAll = generateAll;
    }
}

