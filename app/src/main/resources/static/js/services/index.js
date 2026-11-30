import { openModal } from "../components/modals.js";
import { API_BASE_URL } from "../config/config.js";

const ADMIN_API = API_BASE_URL + "/admin";
const DOCTOR_API = API_BASE_URL + "/doctor/login";

function attachRoleHandlers() {
  const adminBtn = document.getElementById("adminLogin") || document.getElementById("adminBtn");
  if (adminBtn) {
    adminBtn.addEventListener("click", () => {
      if (window.openModal) window.openModal("adminLogin");
    });
  }
  const doctorBtn = document.getElementById("doctorLogin") || document.getElementById("doctorBtn");
  if (doctorBtn) {
    doctorBtn.addEventListener("click", () => {
      if (window.openModal) window.openModal("doctorLogin");
    });
  }
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", attachRoleHandlers);
} else {
  attachRoleHandlers();
}

window.adminLoginHandler = async function () {
  try {
    const usernameInput = document.getElementById("adminUsername") || document.getElementById("username");
    const passwordInput = document.getElementById("adminPassword") || document.getElementById("password");

    const username = usernameInput ? usernameInput.value.trim() : "";
    const password = passwordInput ? passwordInput.value : "";

    const response = await fetch(ADMIN_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username, password }),
    });

    if (!response.ok) {
      alert("Invalid credentials!");
      return;
    }

    const data = await response.json();
    const token = data.token || data.accessToken || "";
    localStorage.setItem("token", token);
    localStorage.setItem("userRole", "admin");

    if (typeof selectRole === "function") {
      selectRole("admin");
    } else {
      window.location.href = `/adminDashboard/${token}`;
    }
  } catch (error) {
    console.error("Admin login error:", error);
    alert("An unexpected error occurred during admin login.");
  }
};

window.doctorLoginHandler = async function () {
  try {
    const emailInput = document.getElementById("doctorEmail") || document.getElementById("email");
    const passwordInput = document.getElementById("doctorPassword") || document.getElementById("password");

    const email = emailInput ? emailInput.value.trim() : "";
    const password = passwordInput ? passwordInput.value : "";

    const response = await fetch(DOCTOR_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password }),
    });

    if (!response.ok) {
      alert("Invalid credentials!");
      return;
    }

    const data = await response.json();
    const token = data.token || data.accessToken || "";
    localStorage.setItem("token", token);
    localStorage.setItem("userRole", "doctor");

    if (typeof selectRole === "function") {
      selectRole("doctor");
    } else {
      window.location.href = `/doctorDashboard/${token}`;
    }
  } catch (error) {
    console.error("Doctor login error:", error);
    alert("An unexpected error occurred during doctor login.");
  }
};
