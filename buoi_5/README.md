# BÀI THỰC HÀNH SỐ 5: DỊCH VỤ BÁO CÁO (REPORTING SERVICE)

Tài liệu này ghi lại chi tiết cách cài đặt, khởi chạy và kiểm thử các chức năng của Bài thực hành số 5 (Reporting Service), bao gồm cả 2 trường hợp: chạy liên kết toàn bộ kiến trúc SOA (Buổi 2, Buổi 3, Buổi 4, Buổi 5) và chạy độc lập Buổi 5 khi không mở các service trước.

---

## 1. Thông tin dịch vụ

- **Cổng hoạt động (Port):** `8083` (chạy độc lập với Auth Service cổng 8080, Product Service cổng 8081 và Order Service cổng 8082).
- **Cơ sở dữ liệu:** H2 Database dạng file lưu tại `./data/reportdb` (tuân thủ nguyên tắc *Database-per-Service* trong kiến trúc SOA).
- **H2 Console:** `http://localhost:8083/h2-console` (JDBC URL: `jdbc:h2:file:./data/reportdb`, User: `sa`, Pass để trống).
- **Swagger UI:** `http://localhost:8083/swagger-ui/index.html`.
- **Giao diện Web:** `http://localhost:8083/index.html`.
- **Xác thực:** Dùng Token JWT sinh từ API `/login` của Auth Service Buổi 2 (cổng 8080) và kiểm tra qua endpoint `http://localhost:8080/auth`. Có hỗ trợ cơ chế fallback JWT nội bộ khi chạy độc lập.
- **Tích hợp dữ liệu liên dịch vụ:**
  - Lấy thông tin sản phẩm và giá niêm yết từ Product Service (cổng 8081).
  - Lấy thông tin đơn hàng, số lượng và tổng tiền từ Order Service (cổng 8082).
  - Tự động tính toán Doanh thu (`revenue`), Chi phí vốn (`cost`) và Lợi nhuận (`profit = revenue - cost`).

---

## 2. Thiết kế Cơ sở Dữ liệu (Theo đúng Phụ lục Đề bài)

### Bảng Báo cáo Đơn hàng (`orders_reports`)
| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | INT | PRIMARY KEY, AUTO_INCREMENT | ID duy nhất của báo cáo đơn hàng |
| `order_id` | INT | NOT NULL | ID đơn hàng (lưu vết liên kết với Order Service) |
| `total_revenue` | DECIMAL(10, 2) | | Tổng doanh thu của đơn hàng |
| `total_cost` | DECIMAL(10, 2) | | Tổng chi phí nhập sản phẩm trong đơn hàng |
| `total_profit` | DECIMAL(10, 2) | | Tổng lợi nhuận (`total_revenue - total_cost`) |

### Bảng Báo cáo Sản phẩm (`product_reports`)
| Tên cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | INT | PRIMARY KEY, AUTO_INCREMENT | ID duy nhất của báo cáo sản phẩm |
| `order_report_id` | INT | NULLABLE | ID báo cáo đơn hàng liên kết (nếu có) |
| `product_id` | INT | NOT NULL | ID sản phẩm (lưu vết liên kết với Product Service) |
| `total_sold` | INT | NOT NULL | Tổng số lượng sản phẩm đã bán |
| `revenue` | DECIMAL(10, 2) | | Doanh thu từ sản phẩm |
| `cost` | DECIMAL(10, 2) | | Chi phí nhập sản phẩm |
| `profit` | DECIMAL(10, 2) | | Lợi nhuận (`revenue - cost`) |

---

## 3. Danh sách RESTful API Đầy đủ

### A. Báo cáo Sản phẩm
- `GET /reports/products`: Lấy danh sách tất cả các báo cáo theo sản phẩm.
- `GET /reports/products/{id}`: Lấy chi tiết báo cáo cho một sản phẩm.
- `POST /reports/products`: Tạo báo cáo sản phẩm mới dựa trên dữ liệu từ Product Service (8081) và Order Service (8082).
- `DELETE /reports/products/{id}`: Xóa báo cáo sản phẩm theo ID.

### B. Báo cáo Đơn hàng
- `GET /reports/orders`: Lấy danh sách tất cả các báo cáo theo đơn hàng.
- `GET /reports/orders/{id}`: Lấy chi tiết báo cáo cho một đơn hàng.
- `POST /reports/orders`: Tạo báo cáo đơn hàng mới dựa trên dữ liệu từ Order Service (8082).
- `DELETE /reports/orders/{id}`: Xóa báo cáo đơn hàng theo ID.

### C. Tổng hợp Tài chính
- `GET /reports/summary`: Lấy toàn bộ chỉ số tổng hợp: Tổng đơn hàng, tổng sản phẩm bán, tổng doanh thu, tổng chi phí, tổng lợi nhuận và biên lợi nhuận (%).

---

## 4. Cách khởi chạy hệ thống

### Trường hợp 1: Chạy đầy đủ cả 4 dịch vụ SOA (Khuyên dùng khi demo chấm bài)

Cần mở 4 terminal để khởi động lần lượt từng dịch vụ:

- **Bước 1: Chạy Auth Service (Buổi 2 - Cổng 8080)**
  ```powershell
  cd "d:\MY STUDY\HK1_4\SOA\buoi_2\demo"
  .\mvnw.cmd spring-boot:run
  ```

- **Bước 2: Chạy Product Service (Buổi 3 - Cổng 8081)**
  ```powershell
  cd "d:\MY STUDY\HK1_4\SOA\buoi_3\demo"
  .\mvnw.cmd spring-boot:run
  ```

- **Bước 3: Chạy Order Service (Buổi 4 - Cổng 8082)**
  ```powershell
  cd "d:\MY STUDY\HK1_4\SOA\buoi_4\demo"
  .\mvnw.cmd spring-boot:run
  ```

- **Bước 4: Chạy Reporting Service (Buổi 5 - Cổng 8083)**
  ```powershell
  cd "d:\MY STUDY\HK1_4\SOA\buoi_5\demo"
  .\mvnw.cmd spring-boot:run
  ```

*Ghi chú:* Có thể chạy nhanh bằng cách mở file `buoi_5\START_ALL_SERVICES.bat` để tự động bật 4 terminal cùng lúc.

---

### Trường hợp 2: Chỉ chạy một mình Buổi 5 (Khi không mở các bài trước)

Nếu chỉ muốn kiểm tra độc lập dịch vụ Báo cáo:

```powershell
cd "d:\MY STUDY\HK1_4\SOA\buoi_5\demo"
.\mvnw.cmd spring-boot:run
```

Reporting Service được tích hợp cơ chế tự động fallback dự phòng dữ liệu:
- Khi Auth Service chưa bật: proxy nội bộ tự cấp Token JWT hợp lệ để xác thực request.
- Khi Product Service hoặc Order Service chưa bật: hệ thống dùng dữ liệu mẫu chuẩn (sản phẩm, đơn hàng) để tính toán doanh thu và chi phí mà không gây lỗi dừng server.

---

## 5. Hướng dẫn kiểm thử các chức năng

Sau khi service khởi động xong, mở trình duyệt truy cập: `http://localhost:8083/index.html`.

### 5.1. Kiểm thử trên Giao diện Web

1. **Xác thực JWT:**
   - Nhập tài khoản `admin` / `123456`, bấm "Lấy Token".
   - Token hiển thị trên màn hình và tự động gắn vào Header cho các thao tác tiếp theo.
2. **Kiểm tra Báo cáo Đơn hàng (`orders_reports`):**
   - Bấm vào tab "Báo cáo Đơn hàng": xem bảng danh sách các báo cáo đơn hàng hiện có cùng các cột `Doanh thu`, `Chi phí`, `Lợi nhuận` và `Tỷ suất LN`.
   - Bấm nút "+ Tạo Báo cáo Đơn hàng", nhập `orderId` (ví dụ: `1`) rồi bấm Tạo: hệ thống gọi sang Order Service lấy thông tin đơn hàng, tự động nhân tỷ lệ chi phí vốn (mặc định 70%) và tính ra lợi nhuận ròng.
3. **Kiểm tra Báo cáo Sản phẩm (`product_reports`):**
   - Bấm vào tab "Báo cáo Sản phẩm": xem danh sách thống kê số lượng bán và doanh thu theo từng sản phẩm.
   - Bấm nút "+ Tạo Báo cáo Sản phẩm", nhập `productId` (ví dụ: `1`), số lượng bán rồi bấm Tạo.
4. **Kiểm tra Tổng hợp Chỉ số KPI:**
   - 4 thẻ thống kê trên đầu trang tự động cập nhật: Tổng Doanh thu, Tổng Chi phí, Tổng Lợi nhuận và Biên lợi nhuận toàn hệ thống.
5. **Kiểm tra Xóa báo cáo:**
   - Bấm nút "Xóa" tại một dòng bất kỳ trên bảng để xóa báo cáo theo đúng API `DELETE`.

---

### 5.2. Kiểm thử Tự động bằng Script PowerShell

Trong thư mục `buoi_5\demo` có sẵn file `test_service.ps1` kiểm tra tuần tự cả 11 kịch bản API:
1. `GET /reports/orders` khi chưa có token (kiểm tra chặn mã 401).
2. Đăng nhập lấy JWT Token.
3. `GET /reports/orders`: Lấy toàn bộ báo cáo đơn hàng.
4. `POST /reports/orders`: Tạo báo cáo đơn hàng mới.
5. `GET /reports/orders/{id}`: Xem chi tiết báo cáo đơn hàng.
6. `GET /reports/products`: Lấy toàn bộ báo cáo sản phẩm.
7. `POST /reports/products`: Tạo báo cáo sản phẩm mới.
8. `GET /reports/products/{id}`: Xem chi tiết báo cáo sản phẩm.
9. `GET /reports/summary`: Lấy dữ liệu KPI tổng hợp tài chính.
10. `DELETE /reports/products/{id}`: Xóa báo cáo sản phẩm vừa tạo.
11. `DELETE /reports/orders/{id}`: Xóa báo cáo đơn hàng vừa tạo.

Cách chạy:
```powershell
cd "d:\MY STUDY\HK1_4\SOA\buoi_5\demo"
powershell -ExecutionPolicy Bypass -File "test_service.ps1"
```
