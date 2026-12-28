# BÀI THỰC HÀNH SỐ 6 – KẾT NỐI QUY TRÌNH VÀ KIỂM THỬ DỊCH VỤ

Sinh viên: **Trương Văn Khôi** · Môn Kiến trúc hướng dịch vụ (SOA)

## 1. Mục tiêu và sự kế thừa

Đề bài 6 (PDF 2 trang do giảng viên cung cấp; bản PDF local không bắt buộc để build/chạy ứng dụng) yêu cầu kết nối những dịch vụ bán hàng đã thực hiện ở các bài trước. Không xây dựng lại backend hay cơ sở dữ liệu.

| Bài | Vai trò | Cổng | Cần chạy? |
|---|---|---:|---|
| 1 | Hello World, làm quen Spring Boot | – | Không |
| 2 | Auth Service, cấp và xác thực JWT | 8080 | Có |
| 3 | Product Service, giá và tồn kho | 8081 | Có |
| 4 | Order Service, đơn hàng, chi tiết và trừ kho | 8082 | Có |
| 5 | Reporting Service, báo cáo tài chính | 8083 | Có |
| 6 | Client Spring Boot + HTML/CSS/JS, điều phối API | 8084 | Có |

## 2. Kiến trúc và dữ liệu

```text
Browser → Bài 6 (8084, adapter cùng origin)
             ├─ Auth 8080: /login, /auth
             ├─ Product 8081: /products → H2 productdb
             ├─ Order 8082: /orders, /order_items → H2 orderdb
             │               └─ GET/PUT Product 8081 (tồn kho)
             └─ Reporting 8083: /reports/* → H2 reportdb
                              ├─ đọc Order 8082
                              └─ đọc Product 8081
```

Bài 6 không có database riêng, không truy cập SQL của service khác. Adapter HTTP chỉ chuyển tiếp các đường dẫn cố định đến localhost, giải quyết hạn chế CORS cũ và giữ nguyên JWT. Không thêm framework, Docker hoặc API Gateway.

## 3. Đối chiếu yêu cầu đề

| Yêu cầu | API thật | Triển khai | Cách chứng minh |
|---|---|---|---|
| Chọn sản phẩm | GET 8081/products | Danh mục, số lượng và tổng tiền | Chrome, đối chiếu GET |
| Đăng nhập | POST 8080/login, GET /auth | JWT Bearer | HTTP và Chrome |
| Tạo đơn | POST 8082/orders | Khách hàng, email, pending | HTTP ID thật |
| Thêm mặt hàng | POST 8082/order_items | Mã, số lượng, đơn giá lúc mua | GET order_items?order_id=… |
| Cập nhật số lượng | PUT 8081/products/{id} | Bài 4 gọi bên trong khi thêm mặt hàng; bài 6 không trừ lặp | GET tồn kho trước/sau |
| Hoàn thành | PUT 8082/orders/{id} | status=completed sau giả lập thanh toán/vận chuyển | GET trạng thái |
| Tạo báo cáo đơn | POST 8083/reports/orders | Tổng doanh thu, tổng vốn | GET chi tiết |
| Tạo báo cáo sản phẩm | POST 8083/reports/products | Mã sản phẩm, tổng bán, revenue, cost, liên kết report ID | GET danh sách + chi tiết |
| Thống kê | GET 8083/reports/orders(/id), /reports/products(/id) | Bảng và chi tiết, KPI | Chrome và đối chiếu số tiền |

DTO hiện tại sử dụng JSON camelCase (productId, orderId, customerName, customerEmail, unitPrice, totalSold) tương đương tên snake_case trong đề. Bảo toàn contract cũ.

**Giá vốn:** Bài 3 không lưu cost. Client cho nhập giá vốn đơn vị, gợi ý 70% giá bán theo giả định mặc định của bài 5. Doanh thu = số lượng × đơn giá lúc đặt; chi phí = số lượng × giá vốn nhập; lợi nhuận = doanh thu − chi phí. Không giả định 70% là giá nhập thật.

**Tránh trùng báo cáo:** Trong overlay tương thích của Bài 6, Bài 5 trước đây tự tạo product_reports khi POST orders report. Thêm tùy chọn opt-in `createProductReports=false` cho luồng bài 6 để gọi riêng POST products như đề. Nếu bỏ qua trường này hoặc true, luồng cũ vẫn hoạt động. Client kiểm tra báo cáo đã có theo order ID + product ID, không ghi đè hay tạo trùng khi chạy lại trong luồng bình thường.

### Tương thích với các bài đã nộp (chỉ trong buoi_6/compat)

- B3: PUT tồn kho có thêm điều kiện expectedQuantity, update nguyên tử nếu tồn kho chưa đổi; PUT cũ không truyền trường này giữ nguyên hành vi.
- B4: bật strict-mode khi chạy B6; không báo lưu mặt hàng thành công nếu PUT kho thất bại; dùng điều kiện expectedQuantity. Khi timeout chưa rõ kết quả, dừng và đối soát, không tự trừ/khôi phục kho lặp.
- B5: đọc JSON upstream có field mở rộng, strict-mode không sử dụng fallback; chỉ trong mode này kiểm chứng số liệu và bảo vệ tạo báo cáo lặp trong một JVM bằng khóa giữ tới khi transaction kết thúc. Tùy chọn createProductReports=false giữ contract mặc định trước.
- Những file gốc của B1–B5 trên Git không bị sửa. Các thay đổi trên chỉ được build cho B6; dữ liệu H2 riêng của từng service vẫn được duy trì.
- Giới hạn: không triển khai distributed transaction, idempotency key cho POST đơn hay cơ chế phục hồi xuyên nhiều instance; khi không rõ kết quả, dừng và xem lại đơn/kho qua API, không retry mù.

## 4. Chạy trên Windows

Yêu cầu: JDK 21 trở lên, Maven Wrapper có sẵn; Python 3.9 trở lên chỉ dùng cho script khởi động/kiểm thử. Trang web không cần Node/npm.

Build tuần tự từ thư mục gốc SOA:

```powershell
cd buoi_6
python build.py
```

Nếu dependency Maven đã có đầy đủ, có thể dùng `python build.py --offline`.
Script build B2–B5 từ source bài đã nộp vào `buoi_6/runtime/build` và chỉ áp các file tương thích trong `buoi_6/compat`; B6 build tại `buoi_6/demo`. Không viết code vào B1–B5. Không dùng các JAR cũ trong target B2–B5 để demo B6.
Sau khi đã có JAR, chạy:
```powershell
python run.py
```
Hoặc mở `START_BAI6.bat`. Mở **http://127.0.0.1:8084/**, tài khoản demo bài 2 `admin` / `123456`. Script kiểm tra các cổng, không chiếm cổng đang dùng; khởi động các dịch vụ nối thật một lần, dùng H2 tách biệt trong runtime mỗi lượt. Nhấn Ctrl+C trong terminal để dừng các PID của lượt đó, không tắt ứng dụng khác. Không dùng H2 cũ của bài 3–5. Runtime bị gitignore. Mỗi lượt launcher tạo thư mục dữ liệu QA/demo riêng và giữ lại file H2; thao tác reload trình duyệt không xóa dữ liệu, dừng/khởi động lại cùng database đã được kiểm thử.

### Demo chấm bài

1. Đăng nhập, xem danh mục thật từ bài 3.
2. Chọn 1 hoặc nhiều sản phẩm với số lượng hợp lệ; nhập tên và email.
3. Tạo đơn: xem ID đơn, các dòng hàng, tổng tiền, tồn kho còn lại.
4. Xác nhận giả lập thanh toán và vận chuyển (completed).
5. Nhập giá vốn đơn vị, tạo hai loại báo cáo.
6. Xem KPI và mở chi tiết từng báo cáo; trình bày nhật ký API (không chứa mật khẩu/JWT).
7. Chọn số lượng vượt kho, quan sát validation và lỗi trên dịch vụ khi gọi API trực tiếp.

Nếu mất kết nối, UI hiển thị lỗi, không hiển thị thành công giả. API các bài cũ không có transaction phân tán hoặc idempotency key; nếu một request POST mất phản hồi, cần đối chiếu ID/GET trước khi thao tác lại. Không tự hoàn tác kho bằng PUT mù hoặc gửi lại POST. Đây là bài tập tích hợp, không phải hệ thống phân tán production.

## 5. Kiểm thử

`python run.py --test` chạy Chrome headless thật với Selenium và ChromeDriver đã cài/cached tương ứng (không tự tải), dùng HTTP thực và đối chứng qua các service, ghi receipt JSON và ảnh PNG trong runtime của lần chạy. Kết quả nghiệm thu chỉ ghi PASS sau khi thực hiện. Các bài cũ vẫn chạy được bằng cách trước đây; bài 6 không thay README cũ hoặc các script của bài khác.

## 6. Giải thích ngắn khi bảo vệ

Bài 6 điều phối dịch vụ độc lập, thay vì gộp chương trình bán hàng vào một backend. JWT do Auth Service phát, client gửi Bearer Token để các service xác thực. Mỗi service chịu trách nhiệm dữ liệu và logic riêng. Khi tạo item thì Order Service gọi API Product để cập nhật tồn kho một lần duy nhất, tổng tiền được tính lại ở Order Service. Sau khi đơn hoàn thành, Reporting Service lưu báo cáo dựa trên dữ liệu thật của đơn và các giá trị vốn do người dùng cung cấp. Báo cáo được đọc lại từ service báo cáo, không phải số liệu tính giả ở giao diện.
