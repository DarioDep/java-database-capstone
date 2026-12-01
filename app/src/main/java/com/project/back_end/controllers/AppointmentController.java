package com.project.back_end.controllers;

import com.project.back_end.models.Appointment;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final Service service;

    public AppointmentController(AppointmentService appointmentService, Service service) {
        this.appointmentService = appointmentService;
        this.service = service;
    }

    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<Map<String, Object>> getAppointments(
            @PathVariable LocalDate date,
            @PathVariable String patientName,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> tv = service.validateToken(token, "doctor");
        if (!tv.getStatusCode().is2xxSuccessful()) {
            Map<String, Object> err = new HashMap<>();
            err.put("message", tv.getBody() != null ? tv.getBody().get("message") : "Invalid token");
            return ResponseEntity.status(tv.getStatusCode()).body(err);
        }
        String clean = ("null".equalsIgnoreCase(patientName) || "all".equalsIgnoreCase(patientName)) ? null : patientName;
        return ResponseEntity.ok(appointmentService.getAppointment(clean, date, token));
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> bookAppointment(
            @PathVariable String token, @RequestBody Appointment appointment) {
        ResponseEntity<Map<String, String>> tv = service.validateToken(token, "patient");
        if (!tv.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.status(tv.getStatusCode()).body(tv.getBody());
        }
        Map<String, String> res = new HashMap<>();
        int valid = service.validateAppointment(appointment);
        if (valid == -1) {
            res.put("message", "Doctor not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(res);
        }
        if (valid == 0) {
            res.put("message", "Appointment slot is unavailable");
            return ResponseEntity.status(HttpStatus.CONFLICT).body(res);
        }
        if (appointmentService.bookAppointment(appointment) == 1) {
            res.put("message", "Appointment booked successfully");
            return ResponseEntity.status(HttpStatus.CREATED).body(res);
        }
        res.put("message", "Failed to book appointment");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(res);
    }

    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateAppointment(
            @PathVariable String token, @RequestBody Appointment appointment) {
        ResponseEntity<Map<String, String>> tv = service.validateToken(token, "patient");
        if (!tv.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.status(tv.getStatusCode()).body(tv.getBody());
        }
        return appointmentService.updateAppointment(appointment);
    }

    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> cancelAppointment(
            @PathVariable long id, @PathVariable String token) {
        ResponseEntity<Map<String, String>> tv = service.validateToken(token, "patient");
        if (!tv.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.status(tv.getStatusCode()).body(tv.getBody());
        }
        return appointmentService.cancelAppointment(id, token);
    }
}
