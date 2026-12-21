package br.com.estante.service;

import br.com.estante.dto.ReportUserRequestDto;
import br.com.estante.entity.User;
import br.com.estante.entity.enums.Role;
import br.com.estante.event.DenunciaEvent;
import br.com.estante.kafka.DenunciaPublisher;
import br.com.estante.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final UserRepository userRepository;
    private final DenunciaPublisher denunciaPublisher;

    public void registrarDenuncia(Long reporterId, ReportUserRequestDto request) {
        if (reporterId.equals(request.reportedUserId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Você não pode denunciar sua própria conta");
        }

        User reporter = userRepository.findById(reporterId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário denunciante não encontrado"));

        User reported = userRepository.findById(request.reportedUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário denunciado não encontrado"));

        if (userRepository.countByRoleAndEnabledTrue(Role.ADMIN) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Nenhum administrador ativo disponível para receber a denúncia"
            );
        }

        DenunciaEvent evento = new DenunciaEvent(
                reporter.getId(),
                reporter.getUsername(),
                reporter.getDisplayName(),
                reporter.getEmail(),
                reported.getId(),
                reported.getUsername(),
                reported.getDisplayName(),
                reported.getEmail(),
                request.reason().trim(),
                Instant.now().toString()
        );

        denunciaPublisher.publicar(evento);
    }
}