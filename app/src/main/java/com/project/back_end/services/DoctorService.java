package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository,
            TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Optional<Doctor> doctorOpt = doctorRepository.findById(doctorId);
        if (doctorOpt.isEmpty() || doctorOpt.get().getAvailableTimes() == null) {
            return List.of();
        }

        LocalDate targetDate = date != null ? date : LocalDate.now();
        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.atTime(LocalTime.MAX);

        List<Appointment> appointments = appointmentRepository
                .findByDoctorIdAndAppointmentTimeBetween(doctorId, start, end);

        Set<String> bookedSlots = appointments.stream()
                .filter(a -> a.getAppointmentTime() != null)
                .map(a -> formatSlot(a.getAppointmentTime().toLocalTime()))
                .collect(Collectors.toSet());

        return doctorOpt.get().getAvailableTimes().stream()
                .filter(slot -> slot != null && !bookedSlots.contains(normalizeSlot(slot)))
                .toList();
    }

    @Transactional
    public int saveDoctor(Doctor doctor) {
        if (doctor == null || doctor.getEmail() == null) {
            return 0;
        }
        Doctor existing = doctorRepository.findByEmail(doctor.getEmail());
        if (existing != null) {
            return -1;
        }
        doctorRepository.save(doctor);
        return 1;
    }

    @Transactional
    public int updateDoctor(Doctor doctor) {
        try {
            if (doctor == null || doctor.getId() == null) {
                return 0;
            }
            Optional<Doctor> existingOpt = doctorRepository.findById(doctor.getId());
            if (existingOpt.isEmpty()) {
                return -1;
            }

            Doctor existing = existingOpt.get();
            existing.setName(doctor.getName());
            existing.setSpecialty(doctor.getSpecialty());
            existing.setEmail(doctor.getEmail());
            if (doctor.getPassword() != null && !doctor.getPassword().isBlank()) {
                existing.setPassword(doctor.getPassword());
            }
            existing.setPhone(doctor.getPhone());
            existing.setAvailableTimes(doctor.getAvailableTimes());

            doctorRepository.save(existing);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        List<Doctor> doctors = doctorRepository.findAll();
        doctors.forEach(d -> {
            if (d.getAvailableTimes() != null) {
                d.getAvailableTimes().size();
            }
        });
        return doctors;
    }

    @Transactional
    public int deleteDoctor(long id) {
        try {
            Optional<Doctor> doctorOpt = doctorRepository.findById(id);
            if (doctorOpt.isEmpty()) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.delete(doctorOpt.get());
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Map<String, String> response = new HashMap<>();
        if (login == null) {
            response.put("message", "Invalid login request");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        String email = login.getEmail() != null ? login.getEmail() : login.getIdentifier();
        String password = login.getPassword();

        if (email == null || email.isBlank() || password == null) {
            response.put("message", "Email and password are required");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        Doctor doctor = doctorRepository.findByEmail(email);
        if (doctor == null || !password.equals(doctor.getPassword())) {
            response.put("message", "Invalid email or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        String token = tokenService != null ? tokenService.generateToken(doctor.getEmail(), "DOCTOR") : "";
        response.put("token", token);
        response.put("message", "Login successful");
        return ResponseEntity.ok(response);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> findDoctorByName(String name) {
        List<Doctor> doctors = doctorRepository.findByNameLike(name != null ? name.trim() : "");
        doctors.forEach(d -> {
            if (d.getAvailableTimes() != null) {
                d.getAvailableTimes().size();
            }
        });
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", doctors);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByNameSpecilityandTime(String name, String specialty, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(
                name != null ? name.trim() : "",
                specialty != null ? specialty.trim() : "");
        List<Doctor> filtered = filterDoctorByTime(doctors, amOrPm);
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", filtered);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndTime(String name, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findByNameLike(name != null ? name.trim() : "");
        List<Doctor> filtered = filterDoctorByTime(doctors, amOrPm);
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", filtered);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndSpecility(String name, String specilty) {
        List<Doctor> doctors = doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(
                name != null ? name.trim() : "",
                specilty != null ? specilty.trim() : "");
        doctors.forEach(d -> {
            if (d.getAvailableTimes() != null) {
                d.getAvailableTimes().size();
            }
        });
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", doctors);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByTimeAndSpecility(String specilty, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findBySpecialtyIgnoreCase(specilty != null ? specilty.trim() : "");
        List<Doctor> filtered = filterDoctorByTime(doctors, amOrPm);
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", filtered);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorBySpecility(String specilty) {
        List<Doctor> doctors = doctorRepository.findBySpecialtyIgnoreCase(specilty != null ? specilty.trim() : "");
        doctors.forEach(d -> {
            if (d.getAvailableTimes() != null) {
                d.getAvailableTimes().size();
            }
        });
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", doctors);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByTime(String amOrPm) {
        List<Doctor> doctors = doctorRepository.findAll();
        List<Doctor> filtered = filterDoctorByTime(doctors, amOrPm);
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", filtered);
        return result;
    }

    private List<Doctor> filterDoctorByTime(List<Doctor> doctors, String amOrPm) {
        if (doctors == null) {
            return List.of();
        }
        if (amOrPm == null || amOrPm.isBlank()) {
            doctors.forEach(d -> {
                if (d.getAvailableTimes() != null) {
                    d.getAvailableTimes().size();
                }
            });
            return doctors;
        }

        String period = amOrPm.trim().toUpperCase(Locale.ROOT);
        return doctors.stream()
                .filter(d -> {
                    if (d.getAvailableTimes() != null) {
                        d.getAvailableTimes().size();
                    } else {
                        return false;
                    }
                    return d.getAvailableTimes().stream().anyMatch(slot -> matchesPeriod(slot, period));
                })
                .toList();
    }

    private boolean matchesPeriod(String slot, String period) {
        if (slot == null || slot.isBlank()) {
            return false;
        }
        String cleaned = slot.trim().toUpperCase(Locale.ROOT);
        if (cleaned.equals(period) || (period.contains(":") && cleaned.contains(period))) {
            return true;
        }
        if (cleaned.contains("AM")) {
            return "AM".equals(period);
        }
        if (cleaned.contains("PM")) {
            return "PM".equals(period);
        }

        try {
            String timePart = cleaned.split("-")[0].trim();
            LocalTime time = LocalTime.parse(timePart.length() == 4 ? "0" + timePart : timePart);
            if ("AM".equals(period)) {
                return time.isBefore(LocalTime.NOON);
            }
            if ("PM".equals(period)) {
                return !time.isBefore(LocalTime.NOON);
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private String formatSlot(LocalTime time) {
        return String.format(Locale.ROOT, "%02d:%02d", time.getHour(), time.getMinute());
    }

    private String normalizeSlot(String slot) {
        String firstPart = slot.trim().split("-")[0].trim();
        return firstPart.length() == 4 ? "0" + firstPart : firstPart;
    }
}
