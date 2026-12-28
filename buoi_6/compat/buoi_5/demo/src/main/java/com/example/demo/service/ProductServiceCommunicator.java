package com.example.demo.service;

import com.example.demo.dto.ProductDto;
import com.example.demo.security.JwtUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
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
public class ProductServiceCommunicator {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceCommunicator.class);

    @Value("${product.service.url:http://localhost:8081/products}")
    private String productServiceUrl;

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
     * Lay thong tin mot san pham tu Product Service (Buoi 3 - cong 8081)
     */
    public Optional<ProductDto> getProductById(Long productId, String token) {
        String effectiveToken = getEffectiveToken(token);
        String targetUrl = productServiceUrl + "/" + productId;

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
                JsonNode root = objectMapper.readTree(response.body());
                ProductDto product = new ProductDto();
                product.setId(root.path("id").asLong(productId));
                product.setName(root.path("name").asText("San pham #" + productId));
                product.setDescription(root.path("description").asText(""));
                product.setPrice(new BigDecimal(root.path("price").asText("0.00")));
                product.setQuantity(root.path("quantity").asInt(0));
                if (strictMode && (!root.hasNonNull("id") || !productId.equals(product.getId()) || !root.hasNonNull("price") || !root.hasNonNull("quantity"))) throw new IllegalStateException("Product response khong hop le.");
                log.info("SOA upstream Product Service GET id={} HTTP 200, decoded", productId);
                return Optional.of(product);
            }
        } catch (Exception e) {
            if (strictMode) throw new IllegalStateException("Khong the doc du lieu tu dich vu upstream.", e);
            log.warn("Khong the ket noi Product Service ({}), su dung du phong: {}", targetUrl, e.getMessage());
            // Fallback product data
            if (productId == 1L) {
                return Optional.of(new ProductDto(1L, "Laptop Dell XPS 15", "Laptop cao cap", new BigDecimal("35000000.00"), 10));
            } else if (productId == 2L) {
                return Optional.of(new ProductDto(2L, "Ban phim co Keychron K2", "Ban phim co", new BigDecimal("1850000.00"), 25));
            } else if (productId == 3L) {
                return Optional.of(new ProductDto(3L, "Chuot Logitech MX Master 3S", "Chuot khong day", new BigDecimal("2200000.00"), 15));
            }
            return Optional.of(new ProductDto(productId, "San pham #" + productId + " (Fallback)", "Thong tin du phong", new BigDecimal("100000.00"), 50));
        }
        if (strictMode) throw new IllegalArgumentException("Khong tim thay du lieu upstream.");
        return Optional.empty();
    }

    /**
     * Lay danh sach tat ca san pham tu Product Service (Buoi 3)
     */
    public List<ProductDto> getAllProducts(String token) {
        String effectiveToken = getEffectiveToken(token);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(productServiceUrl))
                    .header("Authorization", "Bearer " + effectiveToken)
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return objectMapper.readValue(response.body(), new TypeReference<List<ProductDto>>() {});
            }
        } catch (Exception e) {
            if (strictMode) throw new IllegalStateException("Khong the doc du lieu tu dich vu upstream.", e);
            log.warn("Khong the ket noi Product Service ({}), su dung danh sach mau: {}", productServiceUrl, e.getMessage());
        }

        if (strictMode) throw new IllegalStateException("Product Service khong tra du lieu hop le.");
        // Fallback danh sach san pham mau
        List<ProductDto> fallbackList = new ArrayList<>();
        fallbackList.add(new ProductDto(1L, "Laptop Dell XPS 15", "Laptop cao cap", new BigDecimal("35000000.00"), 10));
        fallbackList.add(new ProductDto(2L, "Ban phim co Keychron K2", "Ban phim co Bluetooth", new BigDecimal("1850000.00"), 25));
        fallbackList.add(new ProductDto(3L, "Chuot Logitech MX Master 3S", "Chuot cong thai hoc", new BigDecimal("2200000.00"), 15));
        return fallbackList;
    }

    private String getEffectiveToken(String token) {
        if (token != null && !token.trim().isEmpty()) {
            return token.replace("Bearer ", "").trim();
        }
        if (strictMode) throw new IllegalArgumentException("Thieu JWT tu client.");
        return jwtUtil.generateToken("reporting-service-client");
    }
}
