# Quy ước dự án cho agent – PawCare

## Kiến trúc
- Backend: `pawcare-clinic/backend` (Java 17, Spring Boot 3.3, JPA, MySQL), cổng 8080.
- Frontend: `pawcare-clinic/frontend` (React 18 + Vite), cổng 5173, gọi API qua proxy `/api`.
- Phân tầng: Controller chỉ nhận/trả dữ liệu; luật nghiệp vụ nằm trong `service`; truy vấn nằm trong `repository`.
- Mọi lời gọi HTTP của frontend nằm trong `src/api/staysApi.js`, component không gọi `fetch` trực tiếp.

## Quy tắc bắt buộc (kiểm chứng được)
1. Tên tệp, lớp, biến, hàm, bảng, cột mới bằng tiếng Anh có nghĩa.
2. Lỗi trả `{ "error": "..." }`: 400 dữ liệu sai, 404 không tìm thấy, 409 sai trạng thái/quy tắc. Không để lộ lỗi 500.
3. "Hôm nay" lấy từ `pawcare.today` (`StayService.getToday()`), cấm dùng `LocalDate.now()`.
4. Sức chứa: đếm theo ngày nhận + loại chuồng + `BOOKED`, tối đa `MAX_CAPACITY_PER_TYPE` (4).
5. Tiền là số nguyên VND; phần trăm làm tròn half-up bằng số nguyên, không dùng `float`.
6. Huỷ đơn không xoá dòng dữ liệu.
7. Không sửa `.env`, `database/init.sql`, `sample-agent.diff`, giá trị `PAWCARE_TODAY`, phiên bản thư viện.
8. Không in nội dung `.env`, không commit `.env`, `build/`, `.gradle/`, `node_modules/`, `dist/`.

## Cách kiểm sau mỗi bước
- `cd pawcare-clinic/backend && ./gradlew.bat bootRun` (đường dẫn dự án không được chứa ký tự có dấu).
- Gọi API thật bằng `curl`, so sánh mã HTTP và nội dung với `docs/spec.md`.
- `cd pawcare-clinic/frontend && npm run build` phải không lỗi.
