package com.example.workflow;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ServiceProxyController {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();

    // Chỉ chuyển tiếp tới các API đã xác định, không nhận URL từ trình duyệt.
    static int port(String method, String path) {
        if ("POST".equals(method) && "/login".equals(path)) return 8080;
        if ("GET".equals(method) && "/auth".equals(path)) return 8080;
        if ("GET".equals(method) && path.matches("/products(/[1-9][0-9]*)?")) return 8081;
        if ("GET".equals(method) && path.matches("/(orders|order_items)(/[1-9][0-9]*)?")) return 8082;
        if ("POST".equals(method) && ("/orders".equals(path) || "/order_items".equals(path))) return 8082;
        if ("PUT".equals(method) && path.matches("/orders/[1-9][0-9]*")) return 8082;
        if ("GET".equals(method) && path.matches("/reports/(orders|products)(/[1-9][0-9]*)?")) return 8083;
        if ("POST".equals(method) && path.matches("/reports/(orders|products)")) return 8083;
        if ("GET".equals(method) && "/reports/summary".equals(path)) return 8083;
        return -1;
    }

    @RequestMapping("/**")
    public ResponseEntity<?> proxy(HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        String path = request.getRequestURI().substring(4);
        int port = port(request.getMethod(), path);
        String query = request.getQueryString();
        if (port < 0 || (query != null && !("GET".equals(request.getMethod())
                && "/order_items".equals(path) && query.matches("order_id=[1-9][0-9]*")))) {
            return ResponseEntity.status(404).body(Map.of("message", "API không thuộc quy trình bài 6."));
        }
        if (body != null && body.length > 65536) {
            return ResponseEntity.status(413).body(Map.of("message", "Dữ liệu gửi quá lớn."));
        }
        String auth = request.getHeader("Authorization");
        if (!"/login".equals(path) && (auth == null || !auth.startsWith("Bearer "))) {
            return ResponseEntity.status(401).body(Map.of("message", "Bạn cần đăng nhập."));
        }
        try {
            var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path
                    + (query == null ? "" : "?" + query)))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json");
            if (auth != null) builder.header("Authorization", auth);
            if (body != null && body.length > 0) builder.header("Content-Type", "application/json");
            var upstream = client.send(builder.method(request.getMethod(), body == null
                    ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body)).build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            var response = ResponseEntity.status(upstream.statusCode()).header("Cache-Control", "no-store");
            response.header("X-Content-Type-Options", "nosniff");
            response.header("Content-Type", upstream.headers().firstValue("Content-Type").orElse("application/octet-stream"));
            return response.body(upstream.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(503).body(Map.of("message", "Yêu cầu bị gián đoạn; kiểm tra dữ liệu trước khi gửi lại."));
        } catch (IOException e) {
            return ResponseEntity.status(502).body(Map.of("message", "Không liên lạc được dịch vụ cổng " + port
                    + ". Kiểm tra dịch vụ và dữ liệu trước khi gửi lại."));
        }
    }
}
