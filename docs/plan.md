# Kế hoạch

| Bước | Việc | Cách kiểm |
|---|---|---|
| 0 | Chạy bản gốc với `init.sql` | `/api/health` đúng ngày; 22 đơn; `status=UNKNOWN` trả 500 |
| 1 | 4.1: lọc tên, status 400, huỷ đơn, UI | curl `petName=%20milo%20`, `UNKNOWN`, huỷ #1 hai lần, huỷ #999; dòng vẫn còn trong MySQL |
| 2 | 4.2: đổi ngày, bảng lịch sử, UI | phí 0/15/30 trên #1, #2, #3; #10 chặn lần 3; #12 quá ngày; ngày 26/12 đầy SMALL; `2026-02-31` |
| 3 | 4.3: hoàn tất, báo cáo, UI | PAW10 trên #14 (trần 100.000); #13 một đêm; #1 chưa tới ngày; báo cáo 19/12 và 26/12 |
| 4 | Thử trên giao diện, build, ghi `submission.md` | Playwright thao tác 4.1–4.3, tải lại trang, console không lỗi; `npm run build` |

Mỗi bước một commit. Nạp lại `init.sql` (dừng backend trước) trước khi lấy bằng chứng cuối.
