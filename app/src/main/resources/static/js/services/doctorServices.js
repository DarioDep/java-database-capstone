import { API_BASE_URL } from "../config/config.js";
const DOCTOR_API = API_BASE_URL + "/doctor";

export async function getDoctors() {
  try {
    const r = await fetch(DOCTOR_API);
    if (!r.ok) return [];
    const d = await r.json();
    return d.doctors || [];
  } catch (e) { console.error(e); return []; }
}

export async function deleteDoctor(id, token) {
  try {
    const r = await fetch(`${DOCTOR_API}/${id}/${token}`, { method: "DELETE" });
    const d = await r.json().catch(() => ({}));
    return { success: r.ok, message: d.message || (r.ok ? "Deleted" : "Failed") };
  } catch (e) { return { success: false, message: e.message }; }
}

export async function saveDoctor(doctor, token) {
  try {
    const r = await fetch(`${DOCTOR_API}/${token}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor)
    });
    const d = await r.json().catch(() => ({}));
    return { success: r.ok, message: d.message || (r.ok ? "Added" : "Failed") };
  } catch (e) { return { success: false, message: e.message }; }
}

export async function filterDoctors(name, time, specialty) {
  try {
    const n = name && name.trim() ? encodeURIComponent(name.trim()) : "null";
    const tm = time && time.trim() ? encodeURIComponent(time.trim()) : "null";
    const sp = specialty && specialty.trim() ? encodeURIComponent(specialty.trim()) : "null";
    const r = await fetch(`${DOCTOR_API}/filter/${n}/${tm}/${sp}`);
    if (!r.ok) return [];
    const d = await r.json();
    return d.doctors || [];
  } catch (e) { console.error(e); return []; }
}
