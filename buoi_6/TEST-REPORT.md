# BÀI THỰC HÀNH 6 – BÁO CÁO NGHIỆM THU

Trương Văn Khôi · Learn_SOA · 28/12/2026

**Kết luận: BÀI 6 HOÀN THÀNH TRONG PHẠM VI ĐỀ BÀI – CODEX APPROVED – READY TO SUBMIT (LOCAL).**

## Phiên bản và phạm vi
- GitHub main và local HEAD đối chiếu bằng ls-remote: 043b8437ee1cc3cd2e0ec7c20af0e231791ed63f.
- Bài 1 Hello World, không cần chạy. Bài 2 JWT; bài 3 sản phẩm; bài 4 đơn hàng và chi tiết; bài 5 báo cáo. Client 6 chạy cổng 8084.
- Đề 2 trang, không có hình nhúng/phụ lục. Bảng Acceptance Criteria/API, kiến trúc và hướng dẫn bảo vệ ở README.md.
- Giữ toàn bộ source bài 1–5 trên Git. Chỉ có README bài 5 là thay đổi local của Khôi đã có trước khi bắt đầu, không đụng tới. Không commit, push, merge. Source tương thích chỉ lưu trong buoi_6/compat; build staging riêng, không sửa bài nộp cũ; không thêm DB/schema cho B6.
- Không tác động ESS_MVC, Jira, Azure hoặc database dự án khác.

## Build và kiểm thử
- Maven build/package B2, B3, B4, B5, B6 thành công; B6 clean package lượt cuối.
- 3 test phạm vi B5, 1 test adapter B6: PASS, 0 fail/error/skip trong 4 test đã chạy. B2–4 đóng gói và chạy native HTTP; không tuyên bố chạy full unit suite cũ.
- Lượt QA cuối: runtime/20261228-194839-457033, exit 0, đúng 5 tiến trình thật, Chrome Headless thật. `QA-FINAL-RECEIPT.json`: SHA-256 bytes Windows (CRLF) `93a113c5818976fb71237c7e061bdcc8d5d5d8792ffbb1f2acdb8f4a5400da5b`; bytes Git blob (LF) `5062f502e85ecdb817d88907e7a0e3a6e496a0719cbd5bfbb8d917a0b42b0ab6`. Cùng nội dung JSON; khác line endings.
- H2 của B3, B4, B5 tách biệt, strict mode B6 không fallback; không dùng lại database bài cũ. Ảnh trong screenshots/final là chụp thực từ lượt này.

| Ca | Expected | Actual | Trạng thái |
|---|---|---|---|
| Đăng nhập | JWT thật; sai mật khẩu bị từ chối | POST login + GET auth thành công; wrong password 401 | PASS |
| JWT | Thiếu/sai/hết hạn bị từ chối | proxy missing 401, invalid 401, signed expired demo token Auth 401 (negative probe riêng, không ghi token) | PASS |
| Danh mục | Đọc trực tiếp B3 | GET/products trả 3 sản phẩm seed tồn thật DB | PASS |
| Product CRUD ngoài quy trình | Đề chỉ yêu cầu GET và PUT kho | Conditional PUT và GET chạy; tạo/xóa product không bắt buộc, source bài gốc không đổi | OUT OF SCOPE (POST/DELETE) |
| Tạo đơn hợp lệ | 2 mặt hàng, đúng đơn giá và tổng | Chrome đơn #2, 1 laptop + 2 bàn phím, 38.700.000 | PASS |
| Vượt tồn kho | HTTP 400, không tạo đơn, không đổi kho | Direct B4 request 400, số đơn/kho không đổi | PASS |
| Trừ tồn kho | Mỗi item trừ một lần | Product 1 10→9; 2 25→23, GET và SQL; B4 tự PUT | PASS |
| Đồng thời | Hai người tranh 1 đơn vị chỉ 1 thành công | Hai HTTP thật đồng thời, chỉ 1 item lưu, kho 0 | PASS |
| Sửa trạng thái | pending→completed | UI PUT + GET xác nhận, không gọi dịch vụ thanh toán thật | PASS |
| Xóa đơn pending | Kho được hoàn | Native POST/DELETE đơn test, tồn kho trước/sau bằng nhau | PASS |
| Tạo/xem báo cáo | POST order + POST product; GET list/detail | #2 và đúng 2 báo cáo con, HTTP 201/200 | PASS |
| Số liệu tài chính | Revenue−cost=profit, tổng con bằng đơn | 38.700.000−23.220.000=15.480.000, SQL đối chứng | PASS |
| Không tạo trùng | Cùng order/report chỉ 1 row tương ứng | Hai POST report/order và POST product đồng thời, cùng ID; nút gửi lần lặp bị khóa | PASS |
| Giá vốn âm | Không ghi | UI validation và API strict 400 | PASS |
| Service ngừng | Không báo thành công/ghi fallback | Stop B4 từ chính lượt QA, proxy 502, POST report 500, count không đổi; restart đúng DB | PASS |
| Persistence | Sau restart B4 đơn và items còn đúng | Đơn #2 completed, 2 items, SQL H2 cả 3 DB sau app stop | PASS |
| UI Chrome và mobile | Quy trình thật, giao diện hiển thị | Chrome 1366×1000, 390×844 screenshots; logout/reload; marker đối soát fixture UI được lưu và khóa tạo mới đến xác nhận | PASS (scope UI) |
| Timeout sau khi server đã commit | Không được tự retry mù | Cơ chế marker/đối soát đã kiểm bằng fixture UI; không gây timeout thật tại thời điểm commit | NOT VERIFIED (ngoài mức nghiệm thu đồ án) |

## Bug đã xử lý
1. B5 mapper bỏ qua field thời gian bổ sung; trước đó log lỗi Unrecognized field createdAt dù B4 online và dùng fallback. Final strict log đọc upstream thành công, không ghi fallback khi outage.
2. B4 kiểm tra kết quả cập nhật stock trong strict mode; B3 expectedQuantity conditional PUT nguyên tử, không bán vượt kho do cập nhật số tồn cũ; giữ contract cũ trong overlay.
3. B5 không trùng báo cáo trong một JVM: lock tới transaction completion, kiểm chứng số liệu và idempotence strict; giữ mặc định bài cũ.
4. Client kiểm tra số lượng/giá vốn không âm, JWT 401/logout, khóa POST chưa rõ kết quả qua reload/logout, đối soát thủ công, KPI ghi rõ seed, build staging sạch.
5. Không triển khai distributed transaction toàn hệ thống; không tự trừ/hoàn kho hoặc lặp POST khi timeout không rõ kết quả. Đây là giới hạn đã được Codex chấp nhận cho đồ án.

## Codex independent review

Các báo cáo vòng review trước được lưu riêng trên máy, không đưa vào commit nộp bài; kết luận APPROVED cuối nằm trong `CODEX-ACCEPTANCE-APPROVED.md`.
- CODEX-DESIGN-REVIEW.md: lần đầu 3 P1 và P2, chưa chốt.
- CODEX-DELTA-REVIEW.md: xác nhận các P1 được xử lý; còn 3 P2.
- CODEX-FINAL-REVIEW.md: xác nhận đóng 3 P2; điều kiện duy nhất là final QA.
- CODEX-ACCEPTANCE-APPROVED.md: actual Codex verdict APPROVED sau khi đọc final receipt.

## Bàn giao
- Chạy `BUILD_BAI6.bat` nếu cần build lại; JAR đã có trên máy. Chạy `START_BAI6.bat`, truy cập http://127.0.0.1:8084/ (tài khoản demo theo B2). Ctrl+C dừng các process do script tạo.
- Các file chính: buoi_6/demo (client Java, HTML/CSS/JS, test), buoi_6/compat (4 file B3, 3 file B4, 4 file production + 1 test B5), build.py, run.py, README, screenshots/final, các receipt/report.
- Không đưa runtime, JAR, file H2, cache, Chrome profile lên Git. Luôn chỉ stage buoi_6 sau khi có phép; không stage README bài 5 hoặc các folder unrelated.
- Tất cả tiến trình QA đã dừng, 8080–8084 không có listener do Dot tạo; TIME_WAIT không phải process đang chạy.

## Kiểm tra trước commit
- Snapshot checkout-index chỉ chứa HEAD đã nộp và 37 file staged của B6 (không JAR, H2, file untracked), build lại bằng `python build.py --offline`, rồi `python run.py --test`: BUILD PASS (5 module), 4 scoped tests PASS, Chrome/HTTP PASS, đủ 5 service, toàn bộ flag nghiệm thu true. Receipt lượt 20261228-200601-034636 trùng nội dung và SHA-256 bytes CRLF với receipt cuối trên máy. Test chạy trên máy Windows đã có JDK/Maven cache/Python/Selenium/ChromeDriver theo hướng dẫn. Sau kiểm thử, không có listener 8080–8084. Chỉ cập nhật tài liệu đối chứng này sau test, source staged không đổi.
