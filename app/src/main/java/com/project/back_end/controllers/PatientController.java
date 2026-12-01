package com.project.back_end.controllers;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/patient")
public class PatientController {

    private final PatientService patientService;
    private final Service service;

    public PatientController(PatientService patientService, Service service) {
        this.patientService = patientService;
        this.service = service;
    }

    @GetMapping("/{token}")
    public ResponseEntity<Map<String, Object>> getPatient(@PathVariable String token) {
        ResponseEntity<Map<String, String>> tokenValidation = service.validateToken(token, "patient");
        if (!tokenValidation.getStatusCode().is2xxSuccessful()) {
            Map<String, Object> errorResponse = new HashMap<>();
            Map<String, String> body = tokenValidation.getBody();
            errorResponse.put("message", body != null && body.get("message") != null
                    ? body.get("message")
                    : "Invalid or expired token");
            return ResponseEntity.status(tokenValidation.getStatusCode()).body(errorResponse);
        }

        return patientService.getPatientDetails(token);
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> createPatient(@RequestBody Patient patient) {
        Map<String, String> response = new HashMap<>();

        if (!service.validatePatient(patient)) {
            response.put("message", "Patient with email id or phone no already exist");
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        int created = patientService.createPatient(patient);
        if (created == 1) {
            response.put("message", "Signup successful");
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }

        response.put("message", "Internal server error");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Login login) {
        return service.validatePatientLogin(login);
    }

    @GetMapping({"/{id}/{user}/{token}", "/{id}/{token}"})
    public ResponseEntity<Map<String, Object>> getPatientAppointment(
            @PathVariable Long id,
            @PathVariable(required = false) String user,
            @PathVariable String token) {
        String role = (user != null && !user.isBlank()) ? user : "patient";
        ResponseEntity<Map<String, String>> tokenValidation = service.validateToken(token, role);
        if (!tokenValidation.getStatusCode().is2xxSuccessful()) {
            Map<String, Object> errorResponse = new HashMap<>();
            Map<String, String> body = tokenValidation.getBody();
            errorResponse.put("message", body != null && body.get("message") != null
                    ? body.get("message")
                    : "Invalid or expired token");
            return ResponseEntity.status(tokenValidation.getStatusCode()).body(errorResponse);
        }

        return patientService.getPatientAppointment(id, token);
    }

    @GetMapping("/filter/{condition}/{name}/{token}")
    public ResponseEntity<Map<String, Object>> filterPatientAppointment(
            @PathVariable String condition,
            @PathVariable String name,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> tokenValidation = service.validateToken(token, "patient");
        if (!tokenValidation.getStatusCode().is2xxSuccessful()) {
            Map<String, Object> errorResponse = new HashMap<>();
            Map<String, String> body = tokenValidation.getBody();
            errorResponse.put("message", body != null && body.get("message") != null
                    ? body.get("message")
                    : "Invalid or expired token");
            return ResponseEntity.status(tokenValidation.getStatusCode()).body(errorResponse);
        }

        String cleanCondition = "all".equalsIgnoreCase(condition) || "null".equalsIgnoreCase(condition)
                ? null
                : condition;
        String cleanName = "all".equalsIgnoreCase(name) || "null".equalsIgnoreCase(name) ? null : name;

        return service.filterPatient(cleanCondition, cleanName, token);
    }
}