package br.com.estante.controller;

import br.com.estante.dto.ReportUserRequestDto;
import br.com.estante.security.UserDetailsImplementation;
import br.com.estante.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void reportUser(
            @AuthenticationPrincipal UserDetailsImplementation principal,
            @Valid @RequestBody ReportUserRequestDto request) {
        reportService.registrarDenuncia(principal.getUser().getId(), request);
    }
}