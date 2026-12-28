# Hướng dẫn chạy bài thực hành số 6

## 1. Chuẩn bị phần mềm

- Windows, Git, JDK 21 (cấu hình `JAVA_HOME` nếu cần), Python 3.9 trở lên.
- Trình duyệt web để sử dụng giao diện.
- Maven Wrapper đã có trong repository; lần build đầu cần Internet để tải thư viện. Không cần cài Node.js hay MySQL.
- Đảm bảo các cổng 8080, 8081, 8082, 8083 và 8084 chưa được sử dụng.

Có thể kiểm tra trước bằng `git --version`, `java -version` và `python --version`.

Nếu máy có nhiều JDK, Maven và script chạy dịch vụ có thể chọn hai phiên bản khác nhau. Trong thư mục `buoi_6`, lệnh `python -B -c "import run; print(run.java())"` cho biết Java được script chọn. Hãy kiểm tra phiên bản đó tương thích với Java 21 trước khi chạy.

## 2. Tải project và build

Mở PowerShell, chạy:

```powershell
git clone https://github.com/VanKhoiIT/Learn_SOA.git
cd Learn_SOA/buoi_6
python build.py
```

Script build lần lượt các dịch vụ bài 2–5 và giao diện bài 6. Chờ thông báo `BUILD PASS`. Các phần điều chỉnh tương thích của bài 6 được áp dụng trong thư mục build riêng, không sửa bài 1–5. Nếu đã tải đủ thư viện, có thể build offline bằng `python build.py --offline`.

## 3. Khởi động và đăng nhập

Trong cùng thư mục:

```powershell
python run.py
```

Có thể chạy `BUILD_BAI6.bat` và sau đó `START_BAI6.bat` thay cho hai lệnh tương ứng. Giữ cửa sổ chạy mở cho đến khi sử dụng xong. Khi các dịch vụ báo READY, vào <http://127.0.0.1:8084/>.

Nhập tài khoản demo `admin`, mật khẩu `123456`, nhấn **Đăng nhập JWT**. Sau khi đăng nhập, danh mục sản phẩm được tải tự động.

![Đăng nhập thành công và danh mục sản phẩm](screenshots/final/01-catalog.png)

## 4. Chọn sản phẩm

Nhập số lượng cần mua ở cột **Số lượng mua**. Ví dụ trong một lần chạy với dữ liệu mới, chọn 1 Laptop Dell XPS 15 và 2 bàn phím Keychron K2. Tổng tạm tính là 38.700.000 đồng.

![Chọn sản phẩm và tổng tiền trước khi tạo đơn](screenshots/guide/01-select-products.png)

## 5. Tạo đơn hàng và kiểm tra tồn kho

Nhập họ tên và email khách hàng (ví dụ dùng tên, email giả lập). Nhấn **Tạo đơn và ghi mặt hàng**. Đơn mới có trạng thái `pending`, hiển thị ID, các dòng hàng và tổng tiền.

Sau khi tạo đơn, bảng sản phẩm được tải lại. Trong ví dụ trên, tồn kho laptop từ 10 còn 9; bàn phím từ 25 còn 23. Order Service gọi API của Product Service để trừ kho; không cần trừ kho lần nữa.

![Đơn hàng và tồn kho sau khi mua](screenshots/final/02-order.png)

## 6. Hoàn thành đơn hàng

Nhấn **Xác nhận hoàn thành đơn**. Đề bài giả sử thanh toán và vận chuyển đã hoàn thành, nên chương trình cập nhật trạng thái thành `completed`, không kết nối cổng thanh toán thật.

![Đơn đã được cập nhật trạng thái completed](screenshots/guide/02-completed-order.png)

## 7. Tạo báo cáo

Nhập giá vốn **trên một đơn vị** sản phẩm ở mục Tạo báo cáo. Vì bài 3 chưa lưu giá nhập, giá gợi ý 70% giá bán chỉ là giả định và có thể chỉnh. Để tái hiện ví dụ kiểm thử, nhập:

- Laptop: 21.000.000 đồng/chiếc.
- Bàn phím: 1.110.000 đồng/chiếc.

Nhấn **Tạo báo cáo đơn hàng và sản phẩm**. Hệ thống lưu báo cáo đơn và báo cáo riêng cho từng sản phẩm.

![Kết quả tạo báo cáo](screenshots/final/03-reports.png)

## 8. Xem thống kê và chi tiết

Ở mục **Thống kê bán hàng**, nhấn **Tải báo cáo** nếu cần cập nhật. Bảng báo cáo và các chỉ số tổng hợp đọc từ Reporting Service; tổng có thể bao gồm dữ liệu mẫu được tạo sẵn. Kết quả của riêng đơn vừa tạo nằm ở mục Tạo báo cáo.

Nhấn **Xem** ở dòng báo cáo đơn hàng để xem chi tiết.

![Chi tiết báo cáo đơn hàng](screenshots/guide/03-order-report-detail.png)

Tương tự, nhấn **Xem** ở một dòng báo cáo sản phẩm.

![Chi tiết báo cáo sản phẩm](screenshots/guide/04-product-report-detail.png)

Giao diện còn có phần nhật ký gọi API và hỗ trợ xem trên màn hình nhỏ.

![Giao diện trên màn hình nhỏ](screenshots/final/04-mobile.png)

## 9. Dừng hệ thống

Nhấn **Đăng xuất** nếu muốn thoát tài khoản. Quay lại cửa sổ PowerShell đang chạy `python run.py`, nhấn **Ctrl+C** để dừng năm ứng dụng do script đã khởi động. Mỗi lần khởi động tạo dữ liệu H2 riêng trong `runtime/`, không sử dụng database cũ của các bài trước.

Nếu muốn chạy lại, mở terminal trong `buoi_6` và thực hiện `python run.py` sau khi các cổng đã trống. Chỉ cần build lại khi thay đổi source hoặc chưa có JAR.

**Lưu ý:** Nếu thông báo chưa rõ đơn đã lưu hay chưa do lỗi mạng, dùng phần đối soát để kiểm tra đơn và tồn kho trước khi thử lại. Không tự trừ kho hoặc gửi lại yêu cầu tạo đơn khi chưa xác minh.
