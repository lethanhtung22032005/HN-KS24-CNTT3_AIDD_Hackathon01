# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:** Lê Thanh Tùng
- **Lớp:** HN-KS24-CNTT3
- **Link repository GitHub:** https://github.com/lethanhtung22032005/HN-KS24-CNTT3_AIDD_Hackathon01
- **Hệ điều hành:** Windows 11
- **Phiên bản Java, Node.js:** Java 17.0.21 (Temurin), Node.js 24.11.1

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này):

```text
AGENTS.md      quy ước dự án cho agent
docs/spec.md   đặc tả, trường hợp biên, phạm vi không làm
docs/plan.md   kế hoạch từng bước và cách kiểm

Agent sử dụng: Claude Code (không dùng Antigravity IDE).
Lưu ý khi chạy trên Windows: đường dẫn thư mục dự án không nên chứa ký tự có dấu, nếu không gradlew báo
"Could not find or load main class org.gradle.wrapper.GradleWrapperMain".
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Lọc theo tên, huỷ đơn)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: lọc `" milo "`, trạng thái `UNKNOWN`, huỷ đơn đã huỷ, huỷ đơn không tồn tại).

```shell
# Lọc " milo "
GET /api/stays?petName=%20milo%20
# Lọc tên kết hợp trạng thái
GET /api/stays?petName=BO&status=COMPLETED
# Trạng thái sai -> 400
GET /api/stays?status=UNKNOWN
# Huỷ đơn BOOKED -> 200
POST /api/stays/17/cancel
# Huỷ đơn đã huỷ -> 409
POST /api/stays/17/cancel
# Huỷ đơn COMPLETED -> 409
POST /api/stays/5/cancel
# Huỷ đơn không tồn tại -> 404
POST /api/stays/999/cancel
mysql> SELECT id, pet_name, status FROM stays WHERE id=17;
```

```text
# Lọc " milo "
> GET /api/stays?petName=%20milo%20
[200] {"stays": ["#1 Milo BOOKED"]}

# Lọc tên kết hợp trạng thái
> GET /api/stays?petName=BO&status=COMPLETED
[200] {"stays": ["#19 Bo COMPLETED"]}

# Trạng thái sai -> 400
> GET /api/stays?status=UNKNOWN
[400] {"error": "status must be BOOKED, CANCELLED or COMPLETED"}

# Huỷ đơn BOOKED -> 200
> POST /api/stays/17/cancel
[200] {"stay": {"id": 17, "petName": "Ben", "kennelType": "SMALL", "checkInDate": "2026-12-30", "nights": 1, "totalPrice": 200000, "status": "CANCELLED", "rescheduleCount": 0, "totalFee": 0, "discount": 0, "finalAmount": 0, "completedDate": null}}

# Huỷ đơn đã huỷ -> 409
> POST /api/stays/17/cancel
[409] {"error": "Only BOOKED stays can be changed"}

# Huỷ đơn COMPLETED -> 409
> POST /api/stays/5/cancel
[409] {"error": "Only BOOKED stays can be changed"}

# Huỷ đơn không tồn tại -> 404
> POST /api/stays/999/cancel
[404] {"error": "Stay not found"}

# Dòng vẫn còn trong MySQL sau khi huỷ
> SELECT id, pet_name, status FROM stays WHERE id=17
id	pet_name	status
17	Ben	CANCELLED
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi lịch và lịch sử)

Ghi các ca: phí 0, phí 15%, phí 30%, đổi quá 2 lần, ngày mới đủ chỗ, ngày mới sai, đơn đã qua ngày nhận chuồng, xem lịch sử.

```shell
# Báo trước 5 ngày: phí 0
POST /api/stays/1/reschedule {"newDate": "2026-12-27"}
# Báo trước 2 ngày: phí 15% của 600000 = 90000
POST /api/stays/2/reschedule {"newDate": "2026-12-29"}
# Đúng ngày nhận: phí 30%; LARGE vẫn còn chỗ ngày 26/12 dù SMALL đã đầy
POST /api/stays/3/reschedule {"newDate": "2026-12-26"}
# SMALL ngày 26/12 đã đủ 4 đơn -> 409
POST /api/stays/11/reschedule {"newDate": "2026-12-26"}
# Đơn đã đổi 2 lần -> 409
POST /api/stays/10/reschedule {"newDate": "2026-12-29"}
# Đã qua ngày nhận chuồng -> 409
POST /api/stays/12/reschedule {"newDate": "2026-12-29"}
# Ngày không có thật -> 400
POST /api/stays/15/reschedule {"newDate": "2026-02-31"}
# Ngày mới trước TODAY -> 400
POST /api/stays/15/reschedule {"newDate": "2026-12-19"}
# Trùng ngày hiện tại -> 400
POST /api/stays/15/reschedule {"newDate": "2026-12-21"}
# Đơn CANCELLED -> 409
POST /api/stays/4/reschedule {"newDate": "2026-12-29"}
# Đơn không tồn tại -> 404
POST /api/stays/999/reschedule {"newDate": "2026-12-29"}
# Lịch sử đơn #2 (đọc lại từ MySQL)
GET /api/stays/2/history
mysql> SELECT * FROM reschedule_history;
```

```text
# Báo trước 5 ngày: phí 0
> POST /api/stays/1/reschedule {"newDate": "2026-12-27"}
[200] {"stay": {"id": 1, "petName": "Milo", "kennelType": "SMALL", "checkInDate": "2026-12-27", "nights": 2, "totalPrice": 400000, "status": "BOOKED", "rescheduleCount": 1, "totalFee": 0, "discount": 0, "finalAmount": 0, "completedDate": null}, "fee": 0, "history": [{"id": 1, "stayId": 1, "oldDate": "2026-12-25", "newDate": "2026-12-27", "daysNotice": 5, "fee": 0, "changedOn": "2026-12-20"}]}

# Báo trước 2 ngày: phí 15% của 600000 = 90000
> POST /api/stays/2/reschedule {"newDate": "2026-12-29"}
[200] {"stay": {"id": 2, "petName": "Bong", "kennelType": "SMALL", "checkInDate": "2026-12-29", "nights": 3, "totalPrice": 600000, "status": "BOOKED", "rescheduleCount": 1, "totalFee": 90000, "discount": 0, "finalAmount": 0, "completedDate": null}, "fee": 90000, "history": [{"id": 2, "stayId": 2, "oldDate": "2026-12-22", "newDate": "2026-12-29", "daysNotice": 2, "fee": 90000, "changedOn": "2026-12-20"}]}

# Đúng ngày nhận: phí 30%; LARGE vẫn còn chỗ ngày 26/12 dù SMALL đã đầy
> POST /api/stays/3/reschedule {"newDate": "2026-12-26"}
[200] {"stay": {"id": 3, "petName": "Lucky", "kennelType": "LARGE", "checkInDate": "2026-12-26", "nights": 2, "totalPrice": 500000, "status": "BOOKED", "rescheduleCount": 1, "totalFee": 150000, "discount": 0, "finalAmount": 0, "completedDate": null}, "fee": 150000, "history": [{"id": 3, "stayId": 3, "oldDate": "2026-12-20", "newDate": "2026-12-26", "daysNotice": 0, "fee": 150000, "changedOn": "2026-12-20"}]}

# SMALL ngày 26/12 đã đủ 4 đơn -> 409
> POST /api/stays/11/reschedule {"newDate": "2026-12-26"}
[409] {"error": "No available kennels for this date"}

# Đơn đã đổi 2 lần -> 409
> POST /api/stays/10/reschedule {"newDate": "2026-12-29"}
[409] {"error": "Maximum reschedule limit reached"}

# Đã qua ngày nhận chuồng -> 409
> POST /api/stays/12/reschedule {"newDate": "2026-12-29"}
[409] {"error": "Check-in date has passed"}

# Ngày không có thật -> 400
> POST /api/stays/15/reschedule {"newDate": "2026-02-31"}
[400] {"error": "newDate is not a valid calendar date"}

# Ngày mới trước TODAY -> 400
> POST /api/stays/15/reschedule {"newDate": "2026-12-19"}
[400] {"error": "newDate must differ from current date and not be before today"}

# Trùng ngày hiện tại -> 400
> POST /api/stays/15/reschedule {"newDate": "2026-12-21"}
[400] {"error": "newDate must differ from current date and not be before today"}

# Đơn CANCELLED -> 409
> POST /api/stays/4/reschedule {"newDate": "2026-12-29"}
[409] {"error": "Only BOOKED stays can be changed"}

# Đơn không tồn tại -> 404
> POST /api/stays/999/reschedule {"newDate": "2026-12-29"}
[404] {"error": "Stay not found"}

# Lịch sử đơn #2 (đọc lại từ MySQL)
> GET /api/stays/2/history
[200] {"history": [{"id": 2, "stayId": 2, "oldDate": "2026-12-22", "newDate": "2026-12-29", "daysNotice": 2, "fee": 90000, "changedOn": "2026-12-20"}]}

> SELECT * FROM reschedule_history
id	changed_on	days_notice	fee	new_date	old_date	stay_id
1	2026-12-20	5	0	2026-12-27	2026-12-25	1
2	2026-12-20	2	90000	2026-12-29	2026-12-22	2
3	2026-12-20	0	150000	2026-12-26	2026-12-20	3
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn tất đơn và báo cáo)

Ghi các ca: hoàn tất có `PAW10`, giảm chạm mức 100.000, không nhập mã, mã sai hoặc đơn 1 đêm, đơn chưa tới ngày nhận chuồng, đổi/huỷ sau khi hoàn tất, báo cáo một ngày, báo cáo thiếu ngày.

```shell
# PAW10, 2 đêm: giảm 10% của 400000
POST /api/stays/21/complete {"loyaltyCode": "PAW10"}
# Giảm chạm trần 100000 (10% của 1250000 là 125000)
POST /api/stays/14/complete {"loyaltyCode": "PAW10"}
# Không nhập mã: discount 0
POST /api/stays/12/complete {}
# PAW10 cho đơn 1 đêm -> 400
POST /api/stays/13/complete {"loyaltyCode": "PAW10"}
# Mã sai -> 400
POST /api/stays/20/complete {"loyaltyCode": "ABC"}
# Chưa tới ngày nhận chuồng -> 409
POST /api/stays/15/complete {}
# Hoàn tất lại đơn COMPLETED -> 409
POST /api/stays/14/complete {}
# Đổi lịch sau COMPLETED -> 409
POST /api/stays/14/reschedule {"newDate": "2026-12-29"}
# Huỷ sau COMPLETED -> 409
POST /api/stays/14/cancel
# Báo cáo 20/12 (3 đơn vừa hoàn tất)
GET /api/reports/daily?date=2026-12-20
# Báo cáo 19/12 (dữ liệu mẫu: Mochi, Bo)
GET /api/reports/daily?date=2026-12-19
# Công suất 26/12
GET /api/reports/daily?date=2026-12-26
# Thiếu ngày -> 400
GET /api/reports/daily
# Ngày sai -> 400
GET /api/reports/daily?date=2026-02-31
```

```text
# PAW10, 2 đêm: giảm 10% của 400000
> POST /api/stays/21/complete {"loyaltyCode": "PAW10"}
[200] {"stay": {"id": 21, "petName": "Kem", "kennelType": "SMALL", "checkInDate": "2026-12-19", "nights": 2, "totalPrice": 400000, "status": "COMPLETED", "rescheduleCount": 0, "totalFee": 0, "discount": 40000, "finalAmount": 360000, "completedDate": "2026-12-20"}}

# Giảm chạm trần 100000 (10% của 1250000 là 125000)
> POST /api/stays/14/complete {"loyaltyCode": "PAW10"}
[200] {"stay": {"id": 14, "petName": "Rex", "kennelType": "LARGE", "checkInDate": "2026-12-16", "nights": 5, "totalPrice": 1250000, "status": "COMPLETED", "rescheduleCount": 0, "totalFee": 0, "discount": 100000, "finalAmount": 1150000, "completedDate": "2026-12-20"}}

# Không nhập mã: discount 0
> POST /api/stays/12/complete {}
[200] {"stay": {"id": 12, "petName": "Gau", "kennelType": "LARGE", "checkInDate": "2026-12-18", "nights": 3, "totalPrice": 750000, "status": "COMPLETED", "rescheduleCount": 0, "totalFee": 0, "discount": 0, "finalAmount": 750000, "completedDate": "2026-12-20"}}

# PAW10 cho đơn 1 đêm -> 400
> POST /api/stays/13/complete {"loyaltyCode": "PAW10"}
[400] {"error": "PAW10 requires at least 2 nights"}

# Mã sai -> 400
> POST /api/stays/20/complete {"loyaltyCode": "ABC"}
[400] {"error": "Invalid loyalty code"}

# Chưa tới ngày nhận chuồng -> 409
> POST /api/stays/15/complete {}
[409] {"error": "Check-in date has not arrived yet"}

# Hoàn tất lại đơn COMPLETED -> 409
> POST /api/stays/14/complete {}
[409] {"error": "Only BOOKED stays can be changed"}

# Đổi lịch sau COMPLETED -> 409
> POST /api/stays/14/reschedule {"newDate": "2026-12-29"}
[409] {"error": "Only BOOKED stays can be changed"}

# Huỷ sau COMPLETED -> 409
> POST /api/stays/14/cancel
[409] {"error": "Only BOOKED stays can be changed"}

# Báo cáo 20/12 (3 đơn vừa hoàn tất)
> GET /api/reports/daily?date=2026-12-20
[200] {"date": "2026-12-20", "capacity": {"SMALL": {"booked": 0, "available": 4}, "LARGE": {"booked": 0, "available": 4}}, "revenue": {"count": 3, "totalPrice": 2400000, "totalFee": 0, "discount": 140000, "finalAmount": 2260000}}

# Báo cáo 19/12 (dữ liệu mẫu: Mochi, Bo)
> GET /api/reports/daily?date=2026-12-19
[200] {"date": "2026-12-19", "capacity": {"SMALL": {"booked": 0, "available": 4}, "LARGE": {"booked": 1, "available": 3}}, "revenue": {"count": 2, "totalPrice": 650000, "totalFee": 60000, "discount": 40000, "finalAmount": 670000}}

# Công suất 26/12
> GET /api/reports/daily?date=2026-12-26
[200] {"date": "2026-12-26", "capacity": {"SMALL": {"booked": 4, "available": 0}, "LARGE": {"booked": 1, "available": 3}}, "revenue": {"count": 0, "totalPrice": 0, "totalFee": 0, "discount": 0, "finalAmount": 0}}

# Thiếu ngày -> 400
> GET /api/reports/daily
[400] {"error": "date must be a valid YYYY-MM-DD date"}

# Ngày sai -> 400
> GET /api/reports/daily?date=2026-02-31
[400] {"error": "date is not a valid calendar date"}
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `cancelStay`: xoá khối `if (stay.getStatus() != StayStatus.BOOKED) throw ... CONFLICT` | Huỷ được cả đơn đã hoàn tất hoặc đã huỷ. VD: huỷ #5 (Max, COMPLETED, thực thu 500.000) trả 200, đơn thành CANCELLED và doanh thu ngày 17/12 mất 500.000 | Giữ lại kiểm tra: khác `BOOKED` thì trả 409 |
| 2 | `rescheduleStay`: `countByCheckInDateAndStatus(newDate, BOOKED)` | Đếm gộp SMALL và LARGE. VD: ngày 26/12 có 4 đơn SMALL (#6–#9); đổi #3 (Lucky, LARGE) sang 26/12 bị 409 dù chuồng LARGE còn trống cả 4 chỗ | `countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), BOOKED)` |
| 3 | `daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate)` | Tính khoảng cách giữa ngày cũ và ngày mới, không phải số ngày báo trước. VD: #3 nhận hôm nay 20/12, dời sang 29/12 được phí 0 thay vì 150.000; #1 (25/12 sang 27/12) bị thu 15% thay vì 0; #12 đã quá ngày (18/12) vẫn đổi được | `daysNotice = DAYS.between(getToday(), stay.getCheckInDate())`; `< 0` trả 409; `>= 3` phí 0; `1–2` phí 15%; `0` phí 30% |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
$ git log --oneline
a3dadb3 docs: record run evidence and review of agent diff
ee5128e feat: complete stay with loyalty code and daily report (4.3)
4ce603e feat: reschedule check-in date with fee and history (4.2)
50d0fdf feat: filter by pet name, reject invalid status, cancel stay (4.1)
5ca2792 docs: add agent conventions, spec and plan
ed1520a chore: add original starter-kit

$ git diff --stat ed1520a HEAD
AGENTS.md                                          |  22 ++
 docs/plan.md                                       |  11 +
 docs/spec.md                                       |  39 ++++
 .../com/pawcare/controller/ReportController.java   |  23 ++
 .../com/pawcare/controller/StayController.java     |  32 ++-
 .../java/com/pawcare/dto/CompleteStayRequest.java  |   3 +
 .../src/main/java/com/pawcare/dto/DailyReport.java |  11 +
 .../java/com/pawcare/dto/RescheduleRequest.java    |   3 +
 .../java/com/pawcare/dto/RescheduleResponse.java   |   7 +
 .../pawcare/exception/GlobalExceptionHandler.java  |   6 +
 .../java/com/pawcare/model/RescheduleHistory.java  |  49 +++++
 .../repository/RescheduleHistoryRepository.java    |   9 +
 .../com/pawcare/repository/StayRepository.java     |   1 +
 .../main/java/com/pawcare/service/StayService.java | 158 +++++++++++++-
 pawcare-clinic/frontend/index.html                 |   1 +
 pawcare-clinic/frontend/src/App.jsx                | 232 +++++++++++++++++++-
 pawcare-clinic/frontend/src/api/staysApi.js        |  38 +++-
 pawcare-clinic/frontend/src/styles.css             |   1 +
 submission.md                                      | 236 +++++++++++++++++++--
 19 files changed, 854 insertions(+), 28 deletions(-)

$ git status
On branch main
nothing to commit, working tree clean

$ npm run build
> pawcare-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.46 kB │ gzip:  0.30 kB
dist/assets/index-Ct7n43G1.css    1.00 kB │ gzip:  0.49 kB
dist/assets/index-b9HypkLM.js   151.55 kB │ gzip: 48.43 kB
✓ built in 921ms

Nhận xét: chỉ sửa mã backend/frontend phục vụ 4.1–4.3, thêm tài liệu và điền phiếu. init.sql, .env, sample-agent.diff, build.gradle và package.json không đổi. index.html thêm một dòng favicon rỗng để console không còn lỗi 404.
```
