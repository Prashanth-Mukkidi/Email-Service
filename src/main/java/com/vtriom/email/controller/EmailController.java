package com.vtriom.email.controller;

import com.vtriom.email.dto.EmailRequest;
import com.vtriom.email.dto.EmailResponse;
import com.vtriom.email.service.EmailService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
public class EmailController {

    private final EmailService emailService;

    @PostMapping("/send")
    public ResponseEntity<EmailResponse> sendEmail(@Valid @RequestBody EmailRequest request) {
        emailService.sendEmail(request);
        return ResponseEntity.ok(new EmailResponse(
                "success",
                "Email sent successfully to " + request.getTo()
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<EmailResponse> health() {
        return ResponseEntity.ok(new EmailResponse(
                "UP",
                "Email service is running"
        ));
    }
}
