# Bài thực hành số 6: Kết nối quy trình và kiểm thử các dịch vụ

**Sinh viên:** Trương Văn Khôi
**Môn học:** Kiến trúc hướng dịch vụ (SOA)

## Giới thiệu và mục tiêu

Bài thực hành xây dựng giao diện mua hàng, kết nối các dịch vụ đã làm ở những bài trước. Người dùng có thể chọn sản phẩm, tạo đơn hàng, cập nhật tồn kho, hoàn thành đơn và xem báo cáo bán hàng. Quy trình được kiểm tra trực tiếp trên trình duyệt.

## Dịch vụ sử dụng

| Bài | Dịch vụ | Cổng |
|---|---|---:|
| 2 | Xác thực người dùng (JWT) | 8080 |
| 3 | Quản lý sản phẩm và tồn kho | 8081 |
| 4 | Quản lý đơn hàng và mặt hàng | 8082 |
| 5 | Báo cáo bán hàng | 8083 |
| 6 | Giao diện mua hàng và thống kê | 8084 |

Bài 1 chỉ giới thiệu Spring Boot nên không cần chạy.

Công nghệ: Java 21, Spring Boot, REST API, JWT, H2, HTML, CSS và JavaScript. Maven Wrapper dùng để build; Python dùng cho script chạy các dịch vụ.

## Cách chạy nhanh

Trên Windows, cài Git, JDK 21 và Python 3.9 trở lên. Mở PowerShell:

```powershell
git clone https://github.com/VanKhoiIT/Learn_SOA.git
cd Learn_SOA/buoi_6
python build.py
python run.py
```

Mở <http://127.0.0.1:8084/>. Tài khoản demo: `admin` / `123456`. Khi học xong, nhấn Ctrl+C trong cửa sổ đang chạy để dừng hệ thống.

## Các chức năng đã thực hiện

- Đăng nhập, xem và chọn sản phẩm.
- Tạo đơn hàng, ghi mặt hàng và kiểm tra tồn kho.
- Xác nhận đơn hàng đã hoàn thành (giả lập thanh toán và vận chuyển).
- Tạo báo cáo đơn hàng, báo cáo sản phẩm.
- Xem doanh thu, chi phí, lợi nhuận và chi tiết báo cáo.

Xem [hướng dẫn từng bước](HUONG_DAN.md), [báo cáo bài thực hành](BAO_CAO.md) và [ảnh minh chứng](screenshots/).

![Giao diện bài 6](screenshots/final/01-catalog.png)
