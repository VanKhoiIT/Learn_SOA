package com.example.demo.service;

import com.example.demo.dto.OrderDto;
import com.example.demo.dto.OrderItemDto;
import com.example.demo.security.JwtUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class OrderServiceCommunicator {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceCommunicator.class);

    @Value("${order.service.url:http://localhost:8082/orders}")
    private String orderServiceUrl;

    @Value("${order.service.items-url:http://localhost:8082/order_items}")
    private String orderItemsUrl;

    @Autowired
    private JwtUtil jwtUtil;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    @Value("${reporting.strict-mode:false}")
    private boolean strictMode;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /**
     * Lay thong tin chi tiet mot don hang tu Order Service (Buoi 4 - cong 8082)
     */
    public Optional<OrderDto> getOrderById(Long orderId, String token) {
        String effectiveToken = getEffectiveToken(token);
        String targetUrl = orderServiceUrl + "/" + orderId;

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .header("Authorization", "Bearer " + effectiveToken)
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                OrderDto order = objectMapper.readValue(response.body(), OrderDto.class);
                if (strictMode && !orderId.equals(order.getId())) throw new IllegalStateException("Order ID khong khop.");
                log.info("SOA upstream Order Service GET id={} HTTP 200, decoded", orderId);
                return Optional.of(order);
            }
        } catch (Exception e) {
            if (strictMode) throw new IllegalStateException("Khong the doc du lieu tu dich vu upstream.", e);
            log.warn("Khong the ket noi Order Service ({}), su dung du lieu du phong: {}", targetUrl, e.getMessage());
            // Fallback du lieu don hang mau
            OrderDto fallbackOrder = new OrderDto();
            fallbackOrder.setId(orderId);
            fallbackOrder.setCustomerName("Tran Van B (Fallback)");
            fallbackOrder.setCustomerEmail("tranvanb@gmail.com");
            fallbackOrder.setTotalAmount(new BigDecimal("36850000.00"));
            fallbackOrder.setStatus("pending");

            List<OrderItemDto> items = new ArrayList<>();
            OrderItemDto item1 = new OrderItemDto();
            item1.setId(1L);
            item1.setOrderId(orderId);
            item1.setProductId(1L);
            item1.setProductName("Laptop Dell XPS 15");
            item1.setQuantity(1);
            item1.setUnitPrice(new BigDecimal("35000000.00"));
            item1.setTotalPrice(new BigDecimal("35000000.00"));
            items.add(item1);

            OrderItemDto item2 = new OrderItemDto();
            item2.setId(2L);
            item2.setOrderId(orderId);
            item2.setProductId(2L);
            item2.setProductName("Ban phim co Keychron K2");
            item2.setQuantity(1);
            item2.setUnitPrice(new BigDecimal("1850000.00"));
            item2.setTotalPrice(new BigDecimal("1850000.00"));
            items.add(item2);

            fallbackOrder.setItems(items);
            return Optional.of(fallbackOrder);
        }
        if (strictMode) throw new IllegalArgumentException("Khong tim thay du lieu upstream.");
        return Optional.empty();
    }

    /**
     * Lay danh sach tat ca don hang tu Order Service (Buoi 4)
     */
    public List<OrderDto> getAllOrders(String token) {
        String effectiveToken = getEffectiveToken(token);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(orderServiceUrl))
                    .header("Authorization", "Bearer " + effectiveToken)
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return objectMapper.readValue(response.body(), new TypeReference<List<OrderDto>>() {});
            }
        } catch (Exception e) {
            if (strictMode) throw new IllegalStateException("Khong the doc du lieu tu dich vu upstream.", e);
            log.warn("Khong the ket noi Order Service ({}), su dung danh sach mau: {}", orderServiceUrl, e.getMessage());
        }

        if (strictMode) throw new IllegalStateException("Order Service khong tra du lieu hop le.");
        List<OrderDto> fallbackList = new ArrayList<>();
        getOrderById(1L, token).ifPresent(fallbackList::add);
        return fallbackList;
    }

    /**
     * Lay danh sach tat ca chi tiet mat hang tu Order Service (Buoi 4)
     */
    public List<OrderItemDto> getAllOrderItems(String token) {
        String effectiveToken = getEffectiveToken(token);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(orderItemsUrl))
                    .header("Authorization", "Bearer " + effectiveToken)
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                List<OrderItemDto> items = objectMapper.readValue(response.body(), new TypeReference<List<OrderItemDto>>() {});
                log.info("SOA upstream Order Service GET order_items HTTP 200, decoded {} rows", items.size());
                return items;
            }
        } catch (Exception e) {
            if (strictMode) throw new IllegalStateException("Khong the doc du lieu tu dich vu upstream.", e);
            log.warn("Khong the ket noi Order Items URL ({}), su dung danh sach mau: {}", orderItemsUrl, e.getMessage());
        }

        if (strictMode) throw new IllegalStateException("Order Item Service khong tra du lieu hop le.");
        List<OrderItemDto> fallbackItems = new ArrayList<>();
        OrderItemDto it1 = new OrderItemDto();
        it1.setId(1L);
        it1.setOrderId(1L);
        it1.setProductId(1L);
        it1.setProductName("Laptop Dell XPS 15");
        it1.setQuantity(1);
        it1.setUnitPrice(new BigDecimal("35000000.00"));
        it1.setTotalPrice(new BigDecimal("35000000.00"));
        fallbackItems.add(it1);

        OrderItemDto it2 = new OrderItemDto();
        it2.setId(2L);
        it2.setOrderId(1L);
        it2.setProductId(2L);
        it2.setProductName("Ban phim co Keychron K2");
        it2.setQuantity(1);
        it2.setUnitPrice(new BigDecimal("1850000.00"));
        it2.setTotalPrice(new BigDecimal("1850000.00"));
        fallbackItems.add(it2);

        return fallbackItems;
    }

    private String getEffectiveToken(String token) {
        if (token != null && !token.trim().isEmpty()) {
            return token.replace("Bearer ", "").trim();
        }
        if (strictMode) throw new IllegalArgumentException("Thieu JWT tu client.");
        return jwtUtil.generateToken("reporting-service-client");
    }
}
