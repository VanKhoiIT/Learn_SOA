package com.example.demo.controller;

import com.example.demo.dto.OrderReportRequest;
import com.example.demo.dto.ProductReportRequest;
import com.example.demo.entity.OrderReport;
import com.example.demo.entity.ProductReport;
import com.example.demo.service.ReportingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/reports")
@CrossOrigin(origins = "*")
public class ReportController {

    @Autowired
    private ReportingService reportingService;

    // -------------------------------------------------------------
    // A. BÁO CÁO SẢN PHẨM (PRODUCT REPORTS)
    // -------------------------------------------------------------

    // 1. GET /reports/products: Lay danh sach tat ca cac bao cao theo san pham
    @GetMapping("/products")
    public ResponseEntity<List<ProductReport>> getAllProductReports() {
        List<ProductReport> reports = reportingService.getAllProductReports();
        return ResponseEntity.ok(reports);
    }

    // 2. GET /reports/products/{id}: Lay chi tiet bao cao cho mot san pham
    @GetMapping("/products/{id}")
    public ResponseEntity<?> getProductReportById(@PathVariable("id") Long id) {
        Optional<ProductReport> reportOpt = reportingService.getProductReportById(id);
        if (reportOpt.isPresent()) {
            return ResponseEntity.ok(reportOpt.get());
        }

        Map<String, Object> error = new HashMap<>();
        error.put("status", HttpStatus.NOT_FOUND.value());
        error.put("error", "Not Found");
        error.put("message", "Khong tim thay bao cao san pham co ID: " + id);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    // 5. POST /reports/products: Tao bao cao san pham moi dua tren du lieu tu dich vu quan ly san pham va quan ly don hang
    @PostMapping("/products")
    public ResponseEntity<?> createProductReport(@RequestBody ProductReportRequest request, HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);

        try {
            ProductReport created = reportingService.createProductReport(request, token);
            Map<String, Object> response = new HashMap<>();
            response.put("status", HttpStatus.CREATED.value());
            response.put("message", "Tao bao cao san pham thanh cong!");
            response.put("data", created);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", HttpStatus.BAD_REQUEST.value());
            error.put("error", "Bad Request");
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
            error.put("error", "Internal Server Error");
            error.put("message", "Loi khi tao bao cao san pham: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // 7. DELETE /reports/products/{id}: Xoa bao cao san pham
    @DeleteMapping("/products/{id}")
    public ResponseEntity<?> deleteProductReport(@PathVariable("id") Long id) {
        boolean deleted = reportingService.deleteProductReport(id);
        if (deleted) {
            Map<String, Object> response = new HashMap<>();
            response.put("status", HttpStatus.OK.value());
            response.put("message", "Xoa bao cao san pham co ID " + id + " thanh cong!");
            return ResponseEntity.ok(response);
        }

        Map<String, Object> error = new HashMap<>();
        error.put("status", HttpStatus.NOT_FOUND.value());
        error.put("error", "Not Found");
        error.put("message", "Khong tim thay bao cao san pham co ID: " + id);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    // -------------------------------------------------------------
    // B. BÁO CÁO ĐƠN HÀNG (ORDERS REPORTS)
    // -------------------------------------------------------------

    // 3. GET /reports/orders: Lay danh sach tat ca cac bao cao theo don hang
    @GetMapping("/orders")
    public ResponseEntity<List<OrderReport>> getAllOrderReports() {
        List<OrderReport> reports = reportingService.getAllOrderReports();
        return ResponseEntity.ok(reports);
    }

    // 4. GET /reports/orders/{id}: Lay chi tiet bao cao cho mot don hang
    @GetMapping("/orders/{id}")
    public ResponseEntity<?> getOrderReportById(@PathVariable("id") Long id) {
        Optional<OrderReport> reportOpt = reportingService.getOrderReportById(id);
        if (reportOpt.isPresent()) {
            return ResponseEntity.ok(reportOpt.get());
        }

        Map<String, Object> error = new HashMap<>();
        error.put("status", HttpStatus.NOT_FOUND.value());
        error.put("error", "Not Found");
        error.put("message", "Khong tim thay bao cao don hang co ID: " + id);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    // 6. POST /reports/orders: Tao bao cao don hang moi dua tren du lieu tu dich vu quan ly don hang
    @PostMapping("/orders")
    public ResponseEntity<?> createOrderReport(@RequestBody OrderReportRequest request, HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);

        try {
            OrderReport created = reportingService.createOrderReport(request, token);
            Map<String, Object> response = new HashMap<>();
            response.put("status", HttpStatus.CREATED.value());
            response.put("message", "Tao bao cao don hang thanh cong!");
            response.put("data", created);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", HttpStatus.BAD_REQUEST.value());
            error.put("error", "Bad Request");
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
            error.put("error", "Internal Server Error");
            error.put("message", "Loi khi tao bao cao don hang: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // 8. DELETE /reports/orders/{id}: Xoa bao cao don hang
    @DeleteMapping("/orders/{id}")
    public ResponseEntity<?> deleteOrderReport(@PathVariable("id") Long id) {
        boolean deleted = reportingService.deleteOrderReport(id);
        if (deleted) {
            Map<String, Object> response = new HashMap<>();
            response.put("status", HttpStatus.OK.value());
            response.put("message", "Xoa bao cao don hang co ID " + id + " thanh cong!");
            return ResponseEntity.ok(response);
        }

        Map<String, Object> error = new HashMap<>();
        error.put("status", HttpStatus.NOT_FOUND.value());
        error.put("error", "Not Found");
        error.put("message", "Khong tim thay bao cao don hang co ID: " + id);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    // -------------------------------------------------------------
    // C. TỔNG HỢP KPI TÀI CHÍNH (SUMMARY)
    // -------------------------------------------------------------
    @GetMapping("/summary")
    public ResponseEntity<?> getFinancialSummary(HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        Map<String, Object> summary = reportingService.getFinancialSummary(token);
        return ResponseEntity.ok(summary);
    }

    private String extractToken(HttpServletRequest request) {
        Object tokenAttr = request.getAttribute("jwtToken");
        if (tokenAttr != null) {
            return tokenAttr.toString();
        }
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}

