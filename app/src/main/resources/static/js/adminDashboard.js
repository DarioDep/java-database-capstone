/*
  This script handles the admin dashboard functionality for managing doctors:
  - Loads all doctor cards
  - Filters doctors by name, time, or specialty
  - Adds a new doctor via modal form


  Attach a click listener to the "Add Doctor" button
  When clicked, it opens a modal form using openModal('addDoctor')


  When the DOM is fully loaded:
    - Call loadDoctorCards() to fetch and display all doctors


  Function: loadDoctorCards
  Purpose: Fetch all doctors and display them as cards

    Call getDoctors() from the service layer
    Clear the current content area
    For each doctor returned:
    - Create a doctor card using createDoctorCard()
    - Append it to the content div

    Handle any fetch errors by logging them


  Attach 'input' and 'change' event listeners to the search bar and filter dropdowns
  On any input change, call filterDoctorsOnChange()


  Function: filterDoctorsOnChange
  Purpose: Filter doctors based on name, available time, and specialty

    Read values from the search bar and filters
    Normalize empty values to null
    Call filterDoctors(name, time, specialty) from the service

    If doctors are found:
    - Render them using createDoctorCard()
    If no doctors match the filter:
    - Show a message: "No doctors found with the given filters."

    Catch and display any errors with an alert


  Function: renderDoctorCards
  Purpose: A helper function to render a list of doctors passed to it

    Clear the content area
    Loop through the doctors and append each card to the content area


  Function: adminAddDoctor
  Purpose: Collect form data and add a new doctor to the system

    Collect input values from the modal form
    - Includes name, email, phone, password, specialty, and available times

    Retrieve the authentication token from localStorage
    - If no token is found, show an alert and stop execution

    Build a doctor object with the form values

    Call saveDoctor(doctor, token) from the service

    If save is successful:
    - Show a success message
    - Close the modal and reload the page

    If saving fails, show an error message
*/
import { openModal } from "./components/modals.js";
import { getDoctors, filterDoctors, saveDoctor } from "./services/doctorServices.js";
import { createDoctorCard } from "./components/doctorCard.js";

document.addEventListener("DOMContentLoaded", () => {
  const addDocBtn = document.getElementById("addDocBtn");
  if (addDocBtn) {
    addDocBtn.addEventListener("click", () => {
      openModal("addDoctor");
    });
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

  loadDoctorCards();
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
    contentDiv.innerHTML = "<p>No doctors found</p>";
  }
}

export function renderDoctorCards(doctors) {
  const contentDiv = document.getElementById("content");
  if (!contentDiv) return;

  contentDiv.innerHTML = "";

  if (!doctors || doctors.length === 0) {
    contentDiv.innerHTML = "<p>No doctors found</p>";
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
      contentDiv.innerHTML = "<p>No doctors found</p>";
    }
  }
}

window.adminAddDoctor = async function (event) {
  if (event) {
    event.preventDefault();
  }

  const token = localStorage.getItem("token");
  if (!token) {
    alert("Authentication token missing. Please log in again.");
    return;
  }

  const name = document.getElementById("doctorName")?.value.trim() || "";
  const specialty = (document.getElementById("specialization") || document.getElementById("doctorSpecialty"))?.value.trim() || "";
  const email = document.getElementById("doctorEmail")?.value.trim() || "";
  const password = document.getElementById("doctorPassword")?.value || "";
  const phone = (document.getElementById("doctorPhone")?.value.trim() || "").replace(/\D/g, "");
  const availabilityTime = document.getElementById("doctorAvailability")?.value.trim() || "";

  const availabilityCheckboxes = Array.from(
    document.querySelectorAll('input[name="availability"]:checked')
  ).map((cb) => cb.value);

  const availability =
    availabilityCheckboxes.length > 0
      ? availabilityCheckboxes
      : availabilityTime
        ? [availabilityTime]
        : [];

  const doctorData = {
    name,
    specialty,
    specialization: specialty,
    email,
    password,
    phone,
    mobile: phone,
    availability,
  };

  try {
    const result = await saveDoctor(doctorData, token);
    if (!result || result.success === false) {
      alert(result?.message || "Failed to add doctor. Please check the fields and try again.");
      return;
    }

    alert(result.message || "Doctor added successfully!");

    const modal = document.getElementById("modal");
    if (modal) {
      modal.classList.remove("active");
      modal.style.display = "none";
    }

    await loadDoctorCards();
  } catch (error) {
    console.error("Error saving doctor:", error);
    alert("Failed to add doctor. Please check the fields and try again.");
  }
};