import { createDoctorCard } from "./components/doctorCard.js";
import { openModal } from "./components/modals.js";
import { getDoctors, filterDoctors } from "./services/doctorServices.js";
import { patientLogin, patientSignup } from "./services/patientServices.js";

document.addEventListener("DOMContentLoaded", () => {
  loadDoctorCards();

  const signupBtn = document.getElementById("patientSignup");
  if (signupBtn) {
    signupBtn.addEventListener("click", () => openModal("patientSignup"));
  }

  const loginBtn = document.getElementById("patientLogin");
  if (loginBtn) {
    loginBtn.addEventListener("click", () => openModal("patientLogin"));
  }

  const searchBar = document.getElementById("searchBar");
  if (searchBar) {
    searchBar.addEventListener("input", filterDoctorsOnChange);
  }

  const filterTime = document.getElementById("filterTime");
  if (filterTime) {
    filterTime.addEventListener("change", filterDoctorsOnChange);
  }

  const filterSpecialty = document.getElementById("filterSpecialty");
  if (filterSpecialty) {
    filterSpecialty.addEventListener("change", filterDoctorsOnChange);
  }
});

export async function loadDoctorCards() {
  const contentDiv = document.getElementById("content");
  if (!contentDiv) return;

  contentDiv.innerHTML = "";

  try {
    const doctors = await getDoctors();
    renderDoctorCards(Array.isArray(doctors) ? doctors : []);
  } catch (error) {
    console.error("Error loading doctors:", error);
    contentDiv.innerHTML = "<p>Unable to load doctors at the moment.</p>";
  }
}

export function renderDoctorCards(doctors) {
  const contentDiv = document.getElementById("content");
  if (!contentDiv) return;

  contentDiv.innerHTML = "";

  if (!doctors || doctors.length === 0) {
    contentDiv.innerHTML = "<p>No doctors found with the given filters.</p>";
    return;
  }

  doctors.forEach((doctor) => {
    const card = createDoctorCard(doctor);
    contentDiv.appendChild(card);
  });
}

export async function filterDoctorsOnChange() {
  const name = document.getElementById("searchBar")?.value.trim() || null;
  const time = document.getElementById("filterTime")?.value || null;
  const specialty = document.getElementById("filterSpecialty")?.value || null;
  const contentDiv = document.getElementById("content");

  try {
    const doctors = await filterDoctors(name, time, specialty);
    renderDoctorCards(Array.isArray(doctors) ? doctors : []);
  } catch (error) {
    console.error("Error filtering doctors:", error);
    if (contentDiv) {
      contentDiv.innerHTML = "<p>No doctors found with the given filters.</p>";
    }
  }
}

window.signupPatient = async function () {
  const name = (document.getElementById("signupName") || document.getElementById("name"))?.value.trim() || "";
  const email = (document.getElementById("signupEmail") || document.getElementById("email"))?.value.trim() || "";
  const password = (document.getElementById("signupPassword") || document.getElementById("password"))?.value || "";
  const phone = (document.getElementById("signupPhone") || document.getElementById("phone"))?.value.trim() || "";
  const address = (document.getElementById("signupAddress") || document.getElementById("address"))?.value.trim() || "";

  const patientData = { name, email, password, phone, address };

  try {
    const result = await patientSignup(patientData);
    if (!result || result.success === false) {
      alert(result?.message || "Signup failed. Please check your details and try again.");
      return;
    }

    alert(result.message || "Signup successful! Please log in.");

    const modal = document.getElementById("modal");
    if (modal) {
      modal.classList.remove("active");
      modal.style.display = "none";
    }

    window.location.reload();
  } catch (error) {
    console.error("Patient signup error:", error);
    alert("Signup failed. Please check your details and try again.");
  }
};

window.loginPatient = async function () {
  const email = (document.getElementById("loginEmail") || document.getElementById("email"))?.value.trim() || "";
  const password = (document.getElementById("loginPassword") || document.getElementById("password"))?.value || "";

  try {
    const response = await patientLogin({ email, password });
    if (!response || !response.ok) {
      alert("Invalid credentials! Please try again.");
      return;
    }

    const data = await response.json();
    const token = data?.token || data?.accessToken || "";
    localStorage.setItem("token", token);
    localStorage.setItem("userRole", "loggedPatient");
    window.location.href = "/pages/loggedPatientDashboard.html";
  } catch (error) {
    console.error("Patient login error:", error);
    alert("Invalid credentials! Please try again.");
  }
};