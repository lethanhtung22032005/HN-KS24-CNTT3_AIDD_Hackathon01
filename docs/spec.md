# Đặc tả – PawCare (TODAY = 2026-12-20)

## API
| Method | Đường dẫn | Thành công |
|---|---|---|
| GET | `/api/stays?status=&petName=` | 200 `{stays}` |
| POST | `/api/stays/{id}/cancel` | 200 `{stay}` |
| POST | `/api/stays/{id}/reschedule` body `{newDate}` | 200 `{stay, fee, history}` |
| GET | `/api/stays/{id}/history` | 200 `{history}` |
| POST | `/api/stays/{id}/complete` body `{loyaltyCode?}` | 200 `{stay}` |
| GET | `/api/reports/daily?date=` | 200 báo cáo |

Bảng mới `reschedule_history(id, stay_id, old_date, new_date, days_notice, fee, changed_on)`, do JPA tạo.

## 4.1 Lọc và huỷ
- `petName`: cắt khoảng trắng hai đầu, chứa chuỗi con, không phân biệt hoa thường; rỗng = không lọc; kết hợp được với `status`; giữ thứ tự id tăng dần.
- `status` khác `BOOKED|CANCELLED|COMPLETED` (kể cả `booked`) → 400.
- Huỷ: không có đơn → 404; không phải `BOOKED` → 409.

## 4.2 Đổi ngày (thứ tự kiểm tra)
1. `newDate` sai định dạng hoặc không có thật (`2026-02-31`) → 400.
2. Không có đơn → 404. 3. Không `BOOKED` → 409.
4. Trùng ngày cũ hoặc trước TODAY → 400.
5. `daysNotice` = ngày nhận **cũ** − TODAY; `< 0` → 409.
6. Đã đổi 2 lần → 409. 7. Ngày mới đủ 4 đơn BOOKED cùng loại → 409.
- Phí: `≥3` → 0; `1–2` → 15% totalPrice; `0` → 30% totalPrice. `totalFee` cộng dồn.
- Đơn mẫu đã đổi trước đó (#10, #16) không có dòng lịch sử cũ vì `init.sql` không cung cấp.

## 4.3 Hoàn tất và báo cáo
- Thứ tự: 404 → không `BOOKED` 409 → ngày nhận > TODAY 409 → mã sai 400.
- `loyaltyCode` trống → giảm 0. Chỉ `PAW10` (đúng chữ hoa, bỏ khoảng trắng hai đầu) và `nights ≥ 2`: giảm `min(10% totalPrice, 100000)`; trường hợp khác → 400.
- `finalAmount = totalPrice + totalFee − discount`; `completedDate = TODAY`.
- Báo cáo ngày D: `capacity.SMALL|LARGE = {booked, available}` theo đơn BOOKED có ngày nhận D (`available` không âm);
  `revenue = {count, totalPrice, totalFee, discount, finalAmount}` theo đơn COMPLETED có `completedDate = D`.
  Thiếu hoặc sai ngày → 400.

## Phạm vi không làm
Đăng nhập/phân quyền; sửa hoặc xoá đơn; hoàn phí; phân trang; kiểm tra sức chứa cho các đêm sau ngày nhận (đề chỉ tính ngày nhận);
khoá chống đặt trùng khi nhiều người thao tác đồng thời; sửa `init.sql`; thêm thư viện.
