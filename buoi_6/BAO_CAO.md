# Báo cáo bài thực hành số 6

**Môn học:** Kiến trúc hướng dịch vụ (SOA)
**Sinh viên:** Trương Văn Khôi

## 1. Mục tiêu

Kết nối các dịch vụ bán hàng đã xây dựng ở những bài thực hành trước thành một quy trình mua hàng hoàn chỉnh, đồng thời kiểm tra các dịch vụ bằng giao diện web.

## 2. Phân tích yêu cầu

Quy trình gồm chọn sản phẩm, tạo đơn hàng và các mặt hàng, cập nhật tồn kho, xác nhận đơn hoàn thành, tạo báo cáo và xem thống kê bán hàng.

Bài 6 kế thừa:

- Bài 2: Auth Service cấp JWT để xác thực người dùng.
- Bài 3: Product Service cung cấp danh mục, giá bán và số lượng tồn kho.
- Bài 4: Order Service lưu đơn hàng, chi tiết đơn và cập nhật tồn kho qua Product Service.
- Bài 5: Reporting Service lưu báo cáo đơn hàng, báo cáo sản phẩm và cung cấp thống kê.

Bài 1 là bài làm quen với Spring Boot, không cung cấp dịch vụ nghiệp vụ cần thiết cho quy trình này.

## 3. Cách thực hiện

Bài 6 xây dựng một ứng dụng Spring Boot phục vụ giao diện HTML, CSS và JavaScript. Client gửi REST API qua lớp chuyển tiếp cùng địa chỉ web, kết nối các dịch vụ độc lập trên localhost. Bài 6 không tạo cơ sở dữ liệu riêng; dữ liệu được lưu ở H2 của từng dịch vụ.

| Bước | API của dịch vụ | Xử lý |
|---|---|---|
| Chọn sản phẩm | GET :8081/products | Lấy danh mục, giá và tồn kho, nhập số lượng. |
| Tạo đơn hàng | POST :8082/orders; POST :8082/order_items | Lưu thông tin khách hàng và từng dòng hàng (mã sản phẩm, số lượng, đơn giá khi mua). |
| Cập nhật tồn kho | PUT :8081/products/{id} | Order Service trừ số lượng và client đọc lại kho để kiểm tra. |
| Hoàn thành đơn | PUT :8082/orders/{id} | Cập nhật `status: completed` sau khi giả lập thanh toán, vận chuyển. |
| Tạo báo cáo | POST :8083/reports/orders; POST :8083/reports/products | Lưu doanh thu, chi phí, số lượng bán và báo cáo theo đơn hàng/sản phẩm. |
| Xem thống kê | GET :8083/reports/orders; GET :8083/reports/orders/{id}; GET :8083/reports/products; GET :8083/reports/products/{id} | Hiển thị danh sách và chi tiết hai loại báo cáo. |

Tham số JSON trong các dịch vụ dùng camelCase như `productId`, `unitPrice`, `customerName`, `customerEmail`, `totalSold`, tương ứng với các tên snake_case trong đề. Các trường liên kết đơn/báo cáo được gửi theo API đã xây dựng ở bài trước.

Các file cần điều chỉnh để tích hợp được đặt trong `buoi_6/compat`. Script build dùng bản sao riêng các dịch vụ; không thay đổi source các bài đã nộp. Khi tạo chi tiết đơn hàng, Order Service trừ kho một lần. Reporting Service đối chiếu dữ liệu đơn thực tế rồi lưu báo cáo, không tự lấy dữ liệu thay thế khi mất kết nối.

Do bài 3 chưa có giá nhập, người dùng nhập giá vốn một đơn vị vào giao diện. Doanh thu và chi phí của mỗi dòng được tính theo số lượng thực tế, lợi nhuận bằng doanh thu trừ chi phí.

## 4. Kết quả chạy chương trình

Chương trình được chạy với các dịch vụ thật trên máy và kiểm tra trên Chrome. Ví dụ một đơn hàng đã hoàn thành gồm:

| Sản phẩm | Số lượng | Đơn giá (đ) | Doanh thu (đ) | Chi phí (đ) | Lợi nhuận (đ) |
|---|---:|---:|---:|---:|---:|
| Laptop Dell XPS 15 | 1 | 35.000.000 | 35.000.000 | 21.000.000 | 14.000.000 |
| Bàn phím Keychron K2 | 2 | 1.850.000 | 3.700.000 | 2.220.000 | 1.480.000 |
| **Tổng** | **3** | | **38.700.000** | **23.220.000** | **15.480.000** |

Đây là dữ liệu giả lập của lần kiểm thử, không phải doanh thu kinh doanh thực. Tồn kho laptop giảm 10 → 9 và bàn phím giảm 25 → 23. Trạng thái đơn là `completed`. Báo cáo lưu một dòng cho đơn và hai dòng cho sản phẩm. Số liệu đã đối chiếu với dữ liệu lưu trong H2.

![Đơn hàng và tồn kho](screenshots/final/02-order.png)

![Doanh thu, chi phí, lợi nhuận](screenshots/final/03-reports.png)

Ngoài luồng chính, đã thử đăng nhập sai, số lượng vượt tồn kho và giá vốn âm; các thao tác không hợp lệ bị từ chối. Hai loại báo cáo được đọc lại bằng API danh sách và chi tiết. Xem [hướng dẫn và ảnh các bước](HUONG_DAN.md).

## 5. Nhận xét và kết luận

Bài thực hành cho thấy các dịch vụ riêng có thể phối hợp qua API để hoàn thành một quy trình. Giao diện giúp thực hiện lần lượt các bước thay vì gọi từng API thủ công. Thanh toán và vận chuyển chỉ được giả lập theo yêu cầu đề bài. Khi một dịch vụ gặp lỗi kết nối giữa các lần ghi, cần kiểm tra lại đơn và kho trước khi gửi lại yêu cầu; bài thực hành không triển khai giao dịch phân tán.

Kết quả chạy cho thấy quy trình mua hàng, cập nhật tồn kho, hoàn thành đơn, tạo và tra cứu báo cáo hoạt động với bộ dữ liệu đã kiểm tra.
