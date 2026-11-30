package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final TokenService tokenService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            TokenService tokenService) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.tokenService = tokenService;
    }

    @Transactional
    public int bookAppointment(Appointment appointment) {
        try {
            if (appointment == null || appointment.getDoctor() == null || appointment.getPatient() == null) {
                return 0;
            }
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment) {
        Map<String, String> response = new HashMap<>();
        try {
            if (appointment == null || appointment.getId() == null) {
                response.put("message", "Invalid appointment ID");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            Optional<Appointment> existingOpt = appointmentRepository.findById(appointment.getId());
            if (existingOpt.isEmpty()) {
                response.put("message", "Appointment not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            Appointment existing = existingOpt.get();

            Long newDoctorId = appointment.getDoctor() != null ? appointment.getDoctor().getId() : null;
            Long existingDoctorId = existing.getDoctor() != null ? existing.getDoctor().getId() : null;
            if (newDoctorId == null || (existingDoctorId != null && !existingDoctorId.equals(newDoctorId))) {
                response.put("message", "Invalid doctor ID or doctor mismatch");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            Long newPatientId = appointment.getPatient() != null ? appointment.getPatient().getId() : null;
            Long existingPatientId = existing.getPatient() != null ? existing.getPatient().getId() : null;
            if (newPatientId == null || (existingPatientId != null && !existingPatientId.equals(newPatientId))) {
                response.put("message", "Patient ID does not match the appointment owner");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            Optional<Doctor> doctorOpt = doctorRepository.findById(newDoctorId);
            Optional<Patient> patientOpt = patientRepository.findById(newPatientId);
            if (doctorOpt.isEmpty() || patientOpt.isEmpty()) {
                response.put("message", "Doctor or patient not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            LocalDateTime newTime = appointment.getAppointmentTime();
            if (newTime != null) {
                LocalDateTime start = newTime.toLocalDate().atStartOfDay();
                LocalDateTime end = newTime.toLocalDate().atTime(LocalTime.MAX);
                List<Appointment> doctorAppointments = appointmentRepository
                        .findByDoctorIdAndAppointmentTimeBetween(newDoctorId, start, end);

                boolean slotTaken = doctorAppointments.stream()
                        .anyMatch(a -> !a.getId().equals(existing.getId()) && newTime.equals(a.getAppointmentTime()));
                if (slotTaken) {
                    response.put("message", "Appointment slot is already booked");
                    return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
                }
                existing.setAppointmentTime(newTime);
            }

            existing.setDoctor(doctorOpt.get());
            existing.setPatient(patientOpt.get());
            existing.setStatus(appointment.getStatus());

            appointmentRepository.save(existing);
            response.put("message", "Appointment updated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("message", "Failed to update appointment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @Transactional
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String token) {
        Map<String, String> response = new HashMap<>();
        try {
            Optional<Appointment> appointmentOpt = appointmentRepository.findById(id);
            if (appointmentOpt.isEmpty()) {
                response.put("message", "Appointment not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            Appointment appointment = appointmentOpt.get();
            String emailFromToken = tokenService != null ? tokenService.extractEmail(token) : null;
            if (emailFromToken != null && appointment.getPatient() != null
                    && appointment.getPatient().getEmail() != null
                    && !appointment.getPatient().getEmail().equalsIgnoreCase(emailFromToken)) {
                response.put("message", "Unauthorized to cancel this appointment");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            appointmentRepository.delete(appointment);
            response.put("message", "Appointment cancelled successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("message", "Failed to cancel appointment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAppointment(String pname, LocalDate date, String token) {
        Map<String, Object> result = new HashMap<>();
        LocalDate targetDate = date != null ? date : LocalDate.now();
        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.atTime(LocalTime.MAX);

        Long doctorId = tokenService != null ? tokenService.extractDoctorId(token) : null;
        if (doctorId == null && token != null && !token.isBlank()) {
            String email = tokenService.extractEmail(token);
            if (email != null) {
                Doctor doc = doctorRepository.findByEmail(email);
                if (doc != null) {
                    doctorId = doc.getId();
                }
            }
        }

        List<Appointment> appointments;
        if (doctorId != null && pname != null && !pname.isBlank()) {
            appointments = appointmentRepository
                    .findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                            doctorId, pname.trim(), start, end);
        } else if (doctorId != null) {
            appointments = appointmentRepository
                    .findByDoctorIdAndAppointmentTimeBetween(doctorId, start, end);
        } else {
            appointments = List.of();
        }

        List<AppointmentDTO> dtos = appointments.stream()
                .map(a -> new AppointmentDTO(
                        a.getId(),
                        a.getDoctor() != null ? a.getDoctor().getId() : null,
                        a.getDoctor() != null ? a.getDoctor().getName() : null,
                        a.getPatient() != null ? a.getPatient().getId() : null,
                        a.getPatient() != null ? a.getPatient().getName() : null,
                        a.getPatient() != null ? a.getPatient().getEmail() : null,
                        a.getPatient() != null ? a.getPatient().getPhone() : null,
                        a.getPatient() != null ? a.getPatient().getAddress() : null,
                        a.getAppointmentTime(),
                        a.getStatus()))
                .toList();

        result.put("appointments", dtos);
        return result;
    }

    @Transactional
    public ResponseEntity<Map<String, String>> changeStatus(Long id, int status) {
        Map<String, String> response = new HashMap<>();
        Optional<Appointment> appointmentOpt = appointmentRepository.findById(id);
        if (appointmentOpt.isEmpty()) {
            response.put("message", "Appointment not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        Appointment appointment = appointmentOpt.get();
        appointment.setStatus(status);
        appointmentRepository.save(appointment);
        response.put("message", "Status updated successfully");
        return ResponseEntity.ok(response);
    }
}
