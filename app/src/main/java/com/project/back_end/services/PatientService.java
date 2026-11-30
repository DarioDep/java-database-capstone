package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {

    private static final Logger logger = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public PatientService(
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            TokenService tokenService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    @Transactional
    public int createPatient(Patient patient) {
        try {
            if (patient == null) {
                return 0;
            }
            patientRepository.save(patient);
            return 1;
        } catch (Exception e) {
            logger.error("Error creating patient", e);
            return 0;
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientAppointment(Long id, String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (id == null) {
                response.put("message", "Invalid patient ID");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            Optional<Patient> patientOpt = patientRepository.findById(id);
            if (patientOpt.isEmpty()) {
                response.put("message", "Patient not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            String emailFromToken = tokenService != null ? tokenService.extractEmail(token) : null;
            if (emailFromToken != null && patientOpt.get().getEmail() != null
                    && !patientOpt.get().getEmail().equalsIgnoreCase(emailFromToken)) {
                response.put("message", "Unauthorized access to patient appointments");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            List<Appointment> appointments = appointmentRepository.findByPatientId(id);
            List<AppointmentDTO> dtos = appointments.stream().map(this::toAppointmentDTO).toList();
            response.put("appointments", dtos);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error retrieving appointments for patient {}", id, e);
            response.put("message", "Failed to retrieve appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (id == null) {
                response.put("message", "Invalid patient ID");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            int status = parseConditionStatus(condition);
            if (status == -1) {
                response.put("message", "Invalid condition. Use 'past' or 'future'");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            List<Appointment> appointments =
                    appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(id, status);
            List<AppointmentDTO> dtos = appointments.stream().map(this::toAppointmentDTO).toList();
            response.put("appointments", dtos);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error filtering appointments by condition '{}' for patient {}", condition, id, e);
            response.put("message", "Failed to filter appointments by condition");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctor(String name, Long patientId) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (patientId == null) {
                response.put("message", "Invalid patient ID");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            String doctorName = name != null ? name.trim() : "";
            List<Appointment> appointments =
                    appointmentRepository.filterByDoctorNameAndPatientId(doctorName, patientId);
            List<AppointmentDTO> dtos = appointments.stream().map(this::toAppointmentDTO).toList();
            response.put("appointments", dtos);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error filtering appointments by doctor '{}' for patient {}", name, patientId, e);
            response.put("message", "Failed to filter appointments by doctor");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(
            String condition, String name, long patientId) {
        Map<String, Object> response = new HashMap<>();
        try {
            int status = parseConditionStatus(condition);
            if (status == -1) {
                response.put("message", "Invalid condition. Use 'past' or 'future'");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            String doctorName = name != null ? name.trim() : "";
            List<Appointment> appointments =
                    appointmentRepository.filterByDoctorNameAndPatientIdAndStatus(doctorName, patientId, status);
            List<AppointmentDTO> dtos = appointments.stream().map(this::toAppointmentDTO).toList();
            response.put("appointments", dtos);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error(
                    "Error filtering appointments by doctor '{}' and condition '{}' for patient {}",
                    name,
                    condition,
                    patientId,
                    e);
            response.put("message", "Failed to filter appointments by doctor and condition");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = tokenService != null ? tokenService.extractEmail(token) : null;
            if (email == null || email.isBlank()) {
                response.put("message", "Invalid or missing token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            Patient patient = patientRepository.findByEmail(email);
            if (patient == null) {
                response.put("message", "Patient not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            response.put("patient", patient);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error fetching patient details from token", e);
            response.put("message", "Failed to retrieve patient details");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    private int parseConditionStatus(String condition) {
        if (condition == null) {
            return -1;
        }
        return switch (condition.trim().toLowerCase(Locale.ROOT)) {
            case "past" -> 1;
            case "future" -> 0;
            default -> -1;
        };
    }

    private AppointmentDTO toAppointmentDTO(Appointment a) {
        return new AppointmentDTO(
                a.getId(),
                a.getDoctor() != null ? a.getDoctor().getId() : null,
                a.getDoctor() != null ? a.getDoctor().getName() : null,
                a.getPatient() != null ? a.getPatient().getId() : null,
                a.getPatient() != null ? a.getPatient().getName() : null,
                a.getPatient() != null ? a.getPatient().getEmail() : null,
                a.getPatient() != null ? a.getPatient().getPhone() : null,
                a.getPatient() != null ? a.getPatient().getAddress() : null,
                a.getAppointmentTime(),
                a.getStatus());
    }
}