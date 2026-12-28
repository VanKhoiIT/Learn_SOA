package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.entity.OrderReport;
import com.example.demo.entity.ProductReport;
import com.example.demo.repository.OrderReportRepository;
import com.example.demo.repository.ProductReportRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class ReportingService {

    @Autowired
    private OrderReportRepository orderReportRepository;

    @Autowired
    private ProductReportRepository productReportRepository;

    @Autowired
    private OrderServiceCommunicator orderServiceCommunicator;

    @Autowired
    private ProductServiceCommunicator productServiceCommunicator;

    @Value("${reporting.default-cost-rate:0.70}")
    private double defaultCostRate;

    @Value("${reporting.strict-mode:false}")
    private boolean strictMode;
    // B6 runs one Reporting JVM; hold the lock through transaction completion,
    // not just method return, to serialize check-and-create without a schema change.
    private final java.util.concurrent.locks.ReentrantLock workflowLock = new java.util.concurrent.locks.ReentrantLock();
    private void lockWorkflowTransaction() {
        if (!strictMode) return;
        workflowLock.lock();
        try {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override public void afterCompletion(int status) { workflowLock.unlock(); }
                });
        } catch (RuntimeException e) { workflowLock.unlock(); throw e; }
    }
    private void requireMoney(BigDecimal amount) {
        if (amount == null || amount.signum() < 0 || amount.stripTrailingZeros().scale() > 2
                || amount.compareTo(new BigDecimal("99999999.99")) > 0)
            throw new IllegalArgumentException("Gia tri tien khong hop le.");
    }
    private boolean sameMoney(BigDecimal a, BigDecimal b) { return a != null && b != null && a.compareTo(b) == 0; }


    @PostConstruct
    public void initSampleData() {
        if (orderReportRepository.count() == 0) {
            // Bao cao don hang mau
            BigDecimal revenue = new BigDecimal("36850000.00");
            BigDecimal cost = revenue.multiply(BigDecimal.valueOf(defaultCostRate)).setScale(2, RoundingMode.HALF_UP);
            OrderReport orderReport = new OrderReport(1L, revenue, cost);
            OrderReport savedOrderReport = orderReportRepository.save(orderReport);

            // Bao cao san pham mau
            BigDecimal rev1 = new BigDecimal("35000000.00");
            BigDecimal cost1 = rev1.multiply(BigDecimal.valueOf(defaultCostRate)).setScale(2, RoundingMode.HALF_UP);
            ProductReport prodReport1 = new ProductReport(savedOrderReport.getId(), 1L, 1, rev1, cost1);

            BigDecimal rev2 = new BigDecimal("1850000.00");
            BigDecimal cost2 = rev2.multiply(BigDecimal.valueOf(defaultCostRate)).setScale(2, RoundingMode.HALF_UP);
            ProductReport prodReport2 = new ProductReport(savedOrderReport.getId(), 2L, 1, rev2, cost2);

            productReportRepository.save(prodReport1);
            productReportRepository.save(prodReport2);
        }
    }

    // ==========================================
    // 1. BAO CAO DON HANG (ORDERS REPORTS)
    // ==========================================

    public List<OrderReport> getAllOrderReports() {
        return orderReportRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<OrderReport> getOrderReportById(Long id) {
        return orderReportRepository.findById(id);
    }

    @Transactional
    public OrderReport createOrderReport(OrderReportRequest request, String token) {
        if (request.getOrderId() == null) {
            throw new IllegalArgumentException("Yeu cau can co 'orderId' de tao bao cao don hang!");
        }

        lockWorkflowTransaction();
        // 1. Lay thong tin don hang tu Order Service (Buoi 4)
        Optional<OrderDto> orderOpt = orderServiceCommunicator.getOrderById(request.getOrderId(), token);
        OrderDto order = orderOpt.orElseThrow(() ->
                new IllegalArgumentException("Khong tim thay don hang ID " + request.getOrderId() + " tu Order Service!"));

        // 2. Tinh toan Doanh thu (total_revenue)
        BigDecimal totalRevenue = request.getTotalRevenue() != null
                ? request.getTotalRevenue()
                : (order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO);

        // 3. Tinh toan Chi phi (total_cost)
        BigDecimal totalCost;
        if (request.getTotalCost() != null) {
            totalCost = request.getTotalCost();
        } else {
            double rate = request.getCostRate() != null ? request.getCostRate().doubleValue() : defaultCostRate;
            totalCost = totalRevenue.multiply(BigDecimal.valueOf(rate)).setScale(2, RoundingMode.HALF_UP);
        }

        if (strictMode) {
            requireMoney(totalRevenue); requireMoney(totalCost);
            if (!"completed".equals(order.getStatus()) || !sameMoney(order.getTotalAmount(), totalRevenue))
                throw new IllegalArgumentException("Don hang chua hoan thanh hoac doanh thu khong khop.");
            Optional<OrderReport> previous = orderReportRepository.findByOrderId(request.getOrderId());
            if (previous.isPresent()) {
                OrderReport old = previous.get();
                if (!sameMoney(old.getTotalRevenue(),totalRevenue) || !sameMoney(old.getTotalCost(),totalCost))
                    throw new IllegalArgumentException("Bao cao da ton tai voi so lieu khac.");
                return old;
            }
        }
        // 4. Luu OrderReport
        OrderReport orderReport = new OrderReport(request.getOrderId(), totalRevenue, totalCost);
        OrderReport savedReport = orderReportRepository.save(orderReport);

        // 5. Tu dong tao chi tiet bao cao tung san pham trong don hang (product_reports)
        if (!Boolean.FALSE.equals(request.getCreateProductReports()) && order.getItems() != null && !order.getItems().isEmpty()) {
            for (OrderItemDto item : order.getItems()) {
                BigDecimal itemRev = item.getTotalPrice() != null
                        ? item.getTotalPrice()
                        : (item.getUnitPrice() != null ? item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())) : BigDecimal.ZERO);
                BigDecimal itemCost = itemRev.multiply(BigDecimal.valueOf(defaultCostRate)).setScale(2, RoundingMode.HALF_UP);

                ProductReport pr = new ProductReport(
                        savedReport.getId(),
                        item.getProductId(),
                        item.getQuantity(),
                        itemRev,
                        itemCost
                );
                productReportRepository.save(pr);
            }
        }

        return savedReport;
    }

    @Transactional
    public boolean deleteOrderReport(Long id) {
        if (orderReportRepository.existsById(id)) {
            // Xoa cac product_reports con lien ket
            List<ProductReport> linkedItems = productReportRepository.findByOrderReportId(id);
            productReportRepository.deleteAll(linkedItems);
            orderReportRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // ==========================================
    // 2. BAO CAO SAN PHAM (PRODUCT REPORTS)
    // ==========================================

    public List<ProductReport> getAllProductReports() {
        return productReportRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<ProductReport> getProductReportById(Long id) {
        return productReportRepository.findById(id);
    }

    @Transactional
    public ProductReport createProductReport(ProductReportRequest request, String token) {
        if (request.getProductId() == null) {
            throw new IllegalArgumentException("Yeu cau can co 'productId' de tao bao cao san pham!");
        }

        lockWorkflowTransaction();
        Long productId = request.getProductId();

        // 1. Lay thong tin san pham tu Product Service (Buoi 3)
        Optional<ProductDto> productOpt = productServiceCommunicator.getProductById(productId, token);
        ProductDto product = productOpt.orElse(new ProductDto(productId, "San pham #" + productId, "", BigDecimal.ZERO, 0));

        // 2. Lay du lieu don hang de tong hop so luong ban va doanh thu thuc te tu Order Service (Buoi 4)
        List<OrderItemDto> allItems = orderServiceCommunicator.getAllOrderItems(token);

        int totalSold = 0;
        BigDecimal calculatedRevenue = BigDecimal.ZERO;

        for (OrderItemDto it : allItems) {
            if (productId.equals(it.getProductId())) {
                int q = it.getQuantity() != null ? it.getQuantity() : 0;
                totalSold += q;
                if (it.getTotalPrice() != null) {
                    calculatedRevenue = calculatedRevenue.add(it.getTotalPrice());
                } else if (it.getUnitPrice() != null) {
                    calculatedRevenue = calculatedRevenue.add(it.getUnitPrice().multiply(BigDecimal.valueOf(q)));
                }
            }
        }

        // Neu nguoi dung co truyen so luong / doanh thu tuy bien thi uu tien gia tri do
        if (request.getTotalSold() != null && request.getTotalSold() > 0) {
            totalSold = request.getTotalSold();
        }
        if (request.getRevenue() != null) {
            calculatedRevenue = request.getRevenue();
        } else if (totalSold > 0 && calculatedRevenue.compareTo(BigDecimal.ZERO) == 0 && product.getPrice() != null) {
            calculatedRevenue = product.getPrice().multiply(BigDecimal.valueOf(totalSold));
        }

        // 3. Tinh toan Chi phi nhap hang (cost)
        BigDecimal cost;
        if (request.getCost() != null) {
            cost = request.getCost();
        } else if (request.getUnitCost() != null) {
            cost = request.getUnitCost().multiply(BigDecimal.valueOf(totalSold)).setScale(2, RoundingMode.HALF_UP);
        } else {
            cost = calculatedRevenue.multiply(BigDecimal.valueOf(defaultCostRate)).setScale(2, RoundingMode.HALF_UP);
        }

        if (strictMode) {
            requireMoney(calculatedRevenue); requireMoney(cost);
            if (request.getOrderReportId() == null || totalSold <= 0)
                throw new IllegalArgumentException("Bao cao B6 can lien ket don hang va so luong duong.");
            OrderReport parent = orderReportRepository.findById(request.getOrderReportId())
                    .orElseThrow(() -> new IllegalArgumentException("Bao cao don hang khong ton tai."));
            OrderDto source = orderServiceCommunicator.getOrderById(parent.getOrderId(),token)
                    .orElseThrow(() -> new IllegalArgumentException("Don hang khong ton tai."));
            int exactQty = 0;
            BigDecimal exactRevenue = BigDecimal.ZERO;
            for (OrderItemDto item : source.getItems()) {
                if (productId.equals(item.getProductId())) {
                    exactQty += item.getQuantity();
                    exactRevenue = exactRevenue.add(item.getTotalPrice());
                }
            }
            if (!"completed".equals(source.getStatus()) || exactQty != totalSold || !sameMoney(exactRevenue,calculatedRevenue))
                throw new IllegalArgumentException("So lieu san pham khong khop don hang.");
            List<ProductReport> matches = productReportRepository.findByOrderReportId(parent.getId()).stream()
                    .filter(r -> productId.equals(r.getProductId())).toList();
            if (matches.size() > 1) throw new IllegalArgumentException("Bao cao san pham cu bi trung.");
            if (!matches.isEmpty()) {
                ProductReport old = matches.get(0);
                if (old.getTotalSold() != totalSold || !sameMoney(old.getRevenue(),calculatedRevenue) || !sameMoney(old.getCost(),cost))
                    throw new IllegalArgumentException("Bao cao san pham da ton tai voi so lieu khac.");
                return old;
            }
        }
        // 4. Luu ProductReport
        ProductReport report = new ProductReport(
                request.getOrderReportId(),
                productId,
                totalSold,
                calculatedRevenue,
                cost
        );

        return productReportRepository.save(report);
    }

    @Transactional
    public boolean deleteProductReport(Long id) {
        if (productReportRepository.existsById(id)) {
            productReportRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // ==========================================
    // 3. TONG HOP CHI SO TAI CHINH (KPI SUMMARY)
    // ==========================================

    public Map<String, Object> getFinancialSummary(String token) {
        List<OrderReport> orderReports = orderReportRepository.findAll();
        List<ProductReport> prodReports = productReportRepository.findAll();

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalProfit = BigDecimal.ZERO;

        for (OrderReport o : orderReports) {
            if (o.getTotalRevenue() != null) totalRevenue = totalRevenue.add(o.getTotalRevenue());
            if (o.getTotalCost() != null) totalCost = totalCost.add(o.getTotalCost());
            if (o.getTotalProfit() != null) totalProfit = totalProfit.add(o.getTotalProfit());
        }

        int totalUnitsSold = 0;
        for (ProductReport p : prodReports) {
            if (p.getTotalSold() != null) totalUnitsSold += p.getTotalSold();
        }

        double profitMargin = 0.0;
        if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
            profitMargin = totalProfit.divide(totalRevenue, 4, RoundingMode.HALF_UP).doubleValue() * 100.0;
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalOrdersReported", orderReports.size());
        summary.put("totalProductsReported", prodReports.size());
        summary.put("totalUnitsSold", totalUnitsSold);
        summary.put("totalRevenue", totalRevenue);
        summary.put("totalCost", totalCost);
        summary.put("totalProfit", totalProfit);
        summary.put("profitMarginPercent", Math.round(profitMargin * 100.0) / 100.0);

        return summary;
    }
}
