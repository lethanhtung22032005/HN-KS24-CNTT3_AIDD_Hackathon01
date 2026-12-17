async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchStays({ status = "", petName = "" } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (petName.trim()) params.set("petName", petName);
  return parseResponse(await fetch(`/api/stays?${params}`));
}

async function postJson(url, payload = {}) {
  return parseResponse(
    await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export function cancelStay(id) {
  return postJson(`/api/stays/${id}/cancel`);
}

export async function createStay(payload) {
  return parseResponse(
    await fetch("/api/stays", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export function rescheduleStay(id, newDate) {
  return postJson(`/api/stays/${id}/reschedule`, { newDate });
}

export async function fetchHistory(id) {
  return parseResponse(await fetch(`/api/stays/${id}/history`));
}

export function completeStay(id, loyaltyCode) {
  return postJson(`/api/stays/${id}/complete`, { loyaltyCode });
}

export async function fetchDailyReport(date) {
  return parseResponse(await fetch(`/api/reports/daily?date=${encodeURIComponent(date)}`));
}
