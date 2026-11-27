# Smart Clinic Database Design

## 1. MySQL Relational Schema Design

MySQL is used for structured, relational entities and transactional workflows (such as users, schedules, and appointment bookings) where foreign keys and strict constraints preserve data integrity.

### Table: `admins`
Stores administrator accounts managing clinic access and configuration.

| Column | Data Type | Constraints / Key | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique admin identifier |
| `username` | `VARCHAR(100)` | `NOT NULL`, `UNIQUE` | Login username |
| `email` | `VARCHAR(150)` | `NOT NULL`, `UNIQUE` | Contact and recovery email |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | Hashed credential string |
| `created_at` | `TIMESTAMP` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP` | Account creation timestamp |

### Table: `doctors`
Stores doctor profiles, specialties, and availability slots.

| Column | Data Type | Constraints / Key | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique doctor identifier |
| `full_name` | `VARCHAR(150)` | `NOT NULL` | Doctor display name |
| `specialty` | `VARCHAR(100)` | `NOT NULL` | Medical specialty (e.g., Cardiology, Pediatrics) |
| `email` | `VARCHAR(150)` | `NOT NULL`, `UNIQUE` | Unique doctor email |
| `available_times` | `VARCHAR(255)` | `NOT NULL` | Scheduled availability windows |
| `created_by_admin_id` | `BIGINT` | `FOREIGN KEY -> admins(id)` | Admin who registered the doctor |

### Table: `patients`
Stores patient profile and authentication data.

| Column | Data Type | Constraints / Key | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique patient identifier |
| `full_name` | `VARCHAR(150)` | `NOT NULL` | Patient full name |
| `email` | `VARCHAR(150)` | `NOT NULL`, `UNIQUE` | Unique patient email |
| `phone` | `VARCHAR(30)` | `NOT NULL` | Contact phone number |
| `date_of_birth` | `DATE` | `NOT NULL` | Birth date for clinical context |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | Hashed credential string |

### Table: `appointments`
Links patients and doctors for scheduled consultations and tracks booking status.

| Column | Data Type | Constraints / Key | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique appointment identifier |
| `patient_id` | `BIGINT` | `NOT NULL`, `FOREIGN KEY -> patients(id)` | References booked patient |
| `doctor_id` | `BIGINT` | `NOT NULL`, `FOREIGN KEY -> doctors(id)` | References assigned doctor |
| `appointment_time` | `DATETIME` | `NOT NULL` | Scheduled date and time |
| `status` | `VARCHAR(30)` | `NOT NULL`, `DEFAULT 'SCHEDULED'` | e.g., `SCHEDULED`, `COMPLETED`, `CANCELLED` |
| `notes` | `VARCHAR(500)` | `NULL` | Optional visit notes |

---

## 2. MongoDB Document Schema Design

MongoDB is used for `prescriptions` because clinical prescriptions contain variable lists of medications, dosage instructions, and follow-up notes that evolve naturally without rigid relational join tables.

### Collection: `prescriptions`

```json
{
  "_id": "6749a1c2e4b08f1234567890",
  "appointmentId": 104,
  "patient": {
    "patientId": 12,
    "fullName": "Giulia Conti"
  },
  "doctor": {
    "doctorId": 5,
    "fullName": "Dr. Marco Rossi",
    "specialty": "Cardiology"
  },
  "issuedAt": "2026-11-27T10:30:00Z",
  "diagnosis": "Mild hypertension",
  "medications": [
    {
      "name": "Ramipril",
      "dosage": "5 mg",
      "frequency": "Once daily in the morning",
      "durationDays": 30
    },
    {
      "name": "Low-dose Aspirin",
      "dosage": "100 mg",
      "frequency": "Once daily after lunch",
      "durationDays": 30
    }
  ],
  "instructions": "Monitor blood pressure daily and schedule a follow-up in 4 weeks."
}
### Design Justification

- **Hybrid split (MySQL + MongoDB):** Relational constraints in MySQL prevent orphan bookings and enforce unique emails/usernames across core entities (`admins`, `doctors`, `patients`, `appointments`), while MongoDB stores flexible prescription documents with nested `patient`/`doctor` snapshots and a `medications` array.
- **Referencing vs. embedding in MongoDB:** `appointmentId` links back to the relational appointment record, while `medications` is embedded as an array because medications belong directly to a single prescription and are read together during a visit.
