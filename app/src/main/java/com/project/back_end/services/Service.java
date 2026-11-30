package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@org.springframework.stereotype.Service
public class Service {

    private static final Logger logger = LoggerFactory.getLogger(Service.class);

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public Service(
            TokenService tokenService,
            AdminRepository adminRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            DoctorService doctorService,
            PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> response = new HashMap<>();
        try {
            boolean valid = tokenService != null && tokenService.validateToken(token, user);
            if (!valid) {
                response.put("message", "Invalid or expired token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("message", "Valid token");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error validating token for user {}", user, e);
            response.put("message", "Invalid or expired token");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }

    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        Map<String, String> response = new HashMap<>();
        try {
            if (receivedAdmin == null || receivedAdmin.getUsername() == null || receivedAdmin.getPassword() == null) {
                response.put("message", "Username and password are required");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            Admin admin = adminRepository.findByUsername(receivedAdmin.getUsername());
            if (admin == null || !receivedAdmin.getPassword().equals(admin.getPassword())) {
                response.put("message", "Invalid admin credentials");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String token = tokenService != null ? tokenService.generateToken(admin.getUsername(), "ADMIN") : "";
            response.put("token", token);
            response.put("message", "Login successful");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error authenticating admin", e);
            response.put("message", "Internal server error during admin login");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    public Map<String, Object> filterDoctor(String name, String specialty, String time) {
        boolean hasName = name != null && !name.isBlank();
        boolean hasSpecialty = specialty != null && !specialty.isBlank();
        boolean hasTime = time != null && !time.isBlank();

        if (hasName && hasSpecialty && hasTime) {
            return doctorService.filterDoctorsByNameSpecilityandTime(name, specialty, time);
        }
        if (hasName && hasTime) {
            return doctorService.filterDoctorByNameAndTime(name, time);
        }
        if (hasName && hasSpecialty) {
            return doctorService.filterDoctorByNameAndSpecility(name, specialty);
        }
        if (hasTime && hasSpecialty) {
            return doctorService.filterDoctorByTimeAndSpecility(specialty, time);
        }
        if (hasSpecialty) {
            return doctorService.filterDoctorBySpecility(specialty);
        }
        if (hasTime) {
            return doctorService.filterDoctorsByTime(time);
        }
        if (hasName) {
            return doctorService.findDoctorByName(name);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("doctors", doctorService.getDoctors());
        return result;
    }

    public int validateAppointment(Appointment appointment) {
        try {
            if (appointment == null || appointment.getDoctor() == null || appointment.getDoctor().getId() == null) {
                return -1;
            }

            Long doctorId = appointment.getDoctor().getId();
            Optional<Doctor> doctorOpt = doctorRepository.findById(doctorId);
            if (doctorOpt.isEmpty()) {
                return -1;
            }

            LocalDateTime apptTime = appointment.getAppointmentTime();
            if (apptTime == null) {
                return 0;
            }

            LocalDate date = apptTime.toLocalDate();
            List<String> availableSlots = doctorService.getDoctorAvailability(doctorId, date);
            if (availableSlots == null || availableSlots.isEmpty()) {
                return 0;
            }

            String requestedSlot = formatSlot(apptTime.toLocalTime());
            boolean matched = availableSlots.stream()
                    .anyMatch(slot -> slot != null && normalizeSlot(slot).equals(requestedSlot));
            return matched ? 1 : 0;
        } catch (Exception e) {
            logger.error("Error validating appointment", e);
            return 0;
        }
    }

    public boolean validatePatient(Patient patient) {
        if (patient == null) {
            return false;
        }
        Patient existing = patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone());
        return existing == null;
    }

    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        Map<String, String> response = new HashMap<>();
        try {
            if (login == null) {
                response.put("message", "Invalid login credentials");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String email = login.getEmail() != null ? login.getEmail() : login.getIdentifier();
            String password = login.getPassword();
            if (email == null || email.isBlank() || password == null) {
                response.put("message", "Email and password are required");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            Patient patient = patientRepository.findByEmail(email);
            if (patient == null || !password.equals(patient.getPassword())) {
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String token = tokenService != null ? tokenService.generateToken(patient.getEmail(), "PATIENT") : "";
            response.put("token", token);
            response.put("message", "Login successful");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error authenticating patient", e);
            response.put("message", "Internal server error during patient login");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = tokenService != null ? tokenService.extractEmail(token) : null;
            if (email == null || email.isBlank()) {
                response.put("message", "Invalid or missing token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            Patient patient = patientRepository.findByEmail(email);
            if (patient == null || patient.getId() == null) {
                response.put("message", "Patient not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            Long patientId = patient.getId();
            boolean hasCondition = condition != null && !condition.isBlank();
            boolean hasName = name != null && !name.isBlank();

            if (hasCondition && hasName) {
                return patientService.filterByDoctorAndCondition(condition, name, patientId);
            }
            if (hasCondition) {
                return patientService.filterByCondition(condition, patientId);
            }
            if (hasName) {
                return patientService.filterByDoctor(name, patientId);
            }
            return patientService.getPatientAppointment(patientId, token);
        } catch (Exception e) {
            logger.error("Error filtering patient appointments", e);
            response.put("message", "Failed to filter patient appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    private String formatSlot(LocalTime time) {
        return String.format(Locale.ROOT, "%02d:%02d", time.getHour(), time.getMinute());
    }

    private String normalizeSlot(String slot) {
        String firstPart = slot.trim().split("-")[0].trim();
        return firstPart.length() == 4 ? "0" + firstPart : firstPart;
    }
}