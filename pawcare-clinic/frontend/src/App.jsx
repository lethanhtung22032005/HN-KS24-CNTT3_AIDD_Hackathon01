import { useEffect, useState } from "react";
import {
  cancelStay,
  createStay,
  fetchHealth,
  fetchHistory,
  fetchStays,
  rescheduleStay,
} from "./api/staysApi";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

export default function App() {
  const [today, setToday] = useState("...");
  const [stays, setStays] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [statusFilter, setStatusFilter] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");
  const [reschedule, setReschedule] = useState(null); // { stay, newDate }
  const [history, setHistory] = useState(null); // { stayId, items }
  const [banner, setBanner] = useState(null);

  async function refreshList(nextStatus = statusFilter) {
    try {
      const [healthData, staysData] = await Promise.all([
        fetchHealth(),
        fetchStays({ status: nextStatus, petName: petNameFilter }),
      ]);
      setToday(healthData.today);
      setStays(staysData.stays);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createStay({ ...form, nights: Number(form.nights) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.stay.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCancel(stay) {
    if (!window.confirm(`Huỷ đơn #${stay.id} của ${stay.petName}?`)) return;
    try {
      await cancelStay(stay.id);
      setBanner({ type: "ok", text: `Đã huỷ đơn #${stay.id}` });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
    await refreshList();
  }

  async function handleReschedule(event) {
    event.preventDefault();
    const { stay, newDate } = reschedule;
    try {
      const data = await rescheduleStay(stay.id, newDate);
      setBanner({ type: "ok", text: `Đã đổi ngày đơn #${stay.id}, phí lần này: ${data.fee.toLocaleString("vi-VN")} VND` });
      setHistory({ stayId: stay.id, items: data.history });
      setReschedule(null);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function showHistory(stayId) {
    try {
      const data = await fetchHistory(stayId);
      setHistory({ stayId, items: data.history });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  return (
    <div>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn lưu trú mới</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <input
            placeholder="Tên thú cưng"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
            required
          />
          <input
            placeholder="Tên chủ nuôi"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
            required
          />
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">Chuồng SMALL (200.000/đêm)</option>
            <option value="LARGE">Chuồng LARGE (250.000/đêm)</option>
          </select>
          <input
            type="date"
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
            required
          />
          <input
            type="number"
            min="1"
            max="30"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
            required
          />
          <button type="submit">Đặt lịch</button>
        </form>
      </div>

      <div className="card">
        <h3>Danh sách đơn lưu trú</h3>
        <div className="filter-row">
          <input
            placeholder="Tìm theo tên thú cưng..."
            value={petNameFilter}
            onChange={(e) => setPetNameFilter(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && refreshList()}
          />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="button" onClick={() => refreshList(statusFilter)}>
            Lọc
          </button>
        </div>

        {reschedule && (
          <form className="filter-row" onSubmit={handleReschedule}>
            <span>
              Đổi ngày đơn #{reschedule.stay.id} ({reschedule.stay.petName}), hiện tại {reschedule.stay.checkInDate}
            </span>
            <input
              type="date"
              aria-label="Ngày mới"
              value={reschedule.newDate}
              onChange={(e) => setReschedule({ ...reschedule, newDate: e.target.value })}
              required
            />
            <button type="submit">Xác nhận đổi</button>
            <button type="button" className="secondary" onClick={() => setReschedule(null)}>
              Đóng
            </button>
          </form>
        )}

        {history && (
          <div>
            <h4>
              Lịch sử đổi lịch đơn #{history.stayId}{" "}
              <button type="button" className="secondary" onClick={() => setHistory(null)}>
                Đóng
              </button>
            </h4>
            {history.items.length === 0 ? (
              <p>Chưa có lần đổi nào được ghi lại.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>Ngày cũ</th>
                    <th>Ngày mới</th>
                    <th>Báo trước (ngày)</th>
                    <th>Phí</th>
                    <th>Ngày thực hiện</th>
                  </tr>
                </thead>
                <tbody>
                  {history.items.map((item) => (
                    <tr key={item.id}>
                      <td>{item.oldDate}</td>
                      <td>{item.newDate}</td>
                      <td>{item.daysNotice}</td>
                      <td>{item.fee.toLocaleString("vi-VN")}</td>
                      <td>{item.changedOn}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        )}

        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Thú cưng</th>
              <th>Chủ nuôi</th>
              <th>Chuồng</th>
              <th>Ngày nhận</th>
              <th>Số đêm</th>
              <th>Tổng tiền</th>
              <th>Phí đổi</th>
              <th>Số lần đổi</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {stays.map((stay) => (
              <tr key={stay.id}>
                <td>{stay.id}</td>
                <td>{stay.petName}</td>
                <td>{stay.ownerName}</td>
                <td>{stay.kennelType}</td>
                <td>{stay.checkInDate}</td>
                <td>{stay.nights}</td>
                <td>{stay.totalPrice.toLocaleString("vi-VN")}</td>
                <td>{(stay.totalFee || 0).toLocaleString("vi-VN")}</td>
                <td>{stay.rescheduleCount || 0}</td>
                <td>{stay.status}</td>
                <td className="actions">
                  {stay.status === "BOOKED" && (
                    <>
                      <button type="button" onClick={() => setReschedule({ stay, newDate: "" })}>
                        Đổi ngày
                      </button>
                      <button type="button" className="secondary" onClick={() => handleCancel(stay)}>
                        Huỷ
                      </button>
                    </>
                  )}
                  <button type="button" className="secondary" onClick={() => showHistory(stay.id)}>
                    Lịch sử
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
