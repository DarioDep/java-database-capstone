package com.project.back_end.controllers;

import com.project.back_end.models.Prescription;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.PrescriptionService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("${api.path}prescription")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final Service service;
    private final AppointmentService appointmentService;

    public PrescriptionController(
            PrescriptionService prescriptionService,
            Service service,
            AppointmentService appointmentService) {
        this.prescriptionService = prescriptionService;
        this.service = service;
        this.appointmentService = appointmentService;
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> savePrescription(
            @PathVariable String token, @Valid @RequestBody Prescription prescription) {
        ResponseEntity<Map<String, String>> tv = service.validateToken(token, "doctor");
        if (!tv.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.status(tv.getStatusCode()).body(tv.getBody());
        }
        ResponseEntity<Map<String, String>> saved = prescriptionService.savePrescription(prescription);
        if (saved.getStatusCode().is2xxSuccessful() && prescription.getAppointmentId() != null) {
            appointmentService.changeStatus(prescription.getAppointmentId(), 1);
        }
        return saved;
    }

    @GetMapping("/{appointmentId}/{token}")
    public ResponseEntity<Map<String, Object>> getPrescription(
            @PathVariable Long appointmentId, @PathVariable String token) {
        ResponseEntity<Map<String, String>> tv = service.validateToken(token, "doctor");
        if (!tv.getStatusCode().is2xxSuccessful()) {
            Map<String, Object> err = new HashMap<>();
            err.put("message", tv.getBody() != null ? tv.getBody().get("message") : "Invalid token");
            return ResponseEntity.status(tv.getStatusCode()).body(err);
        }
        return prescriptionService.getPrescription(appointmentId);
    }
}
