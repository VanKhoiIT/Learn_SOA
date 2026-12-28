package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.assertEquals;

class WorkflowOrderReportTest {
    private int productSaves(Boolean createChildren) {
        AtomicInteger count = new AtomicInteger();
        var service = new ReportingService();
        var orderRepo = (OrderReportRepository) Proxy.newProxyInstance(
                OrderReportRepository.class.getClassLoader(), new Class<?>[]{OrderReportRepository.class},
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) return args[0];
                    throw new UnsupportedOperationException(method.getName());
                });
        var productRepo = (ProductReportRepository) Proxy.newProxyInstance(
                ProductReportRepository.class.getClassLoader(), new Class<?>[]{ProductReportRepository.class},
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) { count.incrementAndGet(); return args[0]; }
                    throw new UnsupportedOperationException(method.getName());
                });
        var orders = new OrderServiceCommunicator() {
            @Override public Optional<OrderDto> getOrderById(Long id, String token) {
                assertEquals(8L, id); assertEquals("token", token);
                OrderItemDto item = new OrderItemDto();
                item.setProductId(3L); item.setQuantity(2); item.setTotalPrice(new BigDecimal("200.00"));
                OrderDto order = new OrderDto();
                order.setId(id); order.setTotalAmount(new BigDecimal("200.00")); order.setItems(List.of(item));
                return Optional.of(order);
            }
        };
        ReflectionTestUtils.setField(service, "orderReportRepository", orderRepo);
        ReflectionTestUtils.setField(service, "productReportRepository", productRepo);
        ReflectionTestUtils.setField(service, "orderServiceCommunicator", orders);
        ReflectionTestUtils.setField(service, "defaultCostRate", 0.70);
        OrderReportRequest req = new OrderReportRequest(8L, new BigDecimal("200.00"), new BigDecimal("120.00"));
        req.setCreateProductReports(createChildren);
        service.createOrderReport(req, "token");
        return count.get();
    }

    @Test void legacyRequestStillCreatesProductReports() { assertEquals(1, productSaves(null)); }
    @Test void explicitLegacyModeStillCreatesProductReports() { assertEquals(1, productSaves(true)); }
    @Test void workflowCreatesProductReportsThroughSeparateApi() { assertEquals(0, productSaves(false)); }
}
