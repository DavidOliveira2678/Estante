package br.com.estante.service;

import br.com.estante.entity.Book;
import br.com.estante.entity.Review;
import br.com.estante.entity.User;
import br.com.estante.event.DenunciaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private static final int MAX_PREVIEW_LENGTH = 500;
    private static final DateTimeFormatter DATA_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")
                    .withZone(ZoneId.of("America/Sao_Paulo"));

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:}")
    private String mailFrom;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public void enviarNovaResenha(User destinatario, User autor, Book livro, Review resenha) {
        if (destinatario.getEmail() == null || destinatario.getEmail().isBlank()) {
            return;
        }
        String remetente = resolverRemetente();
        if (remetente == null) {
            log.warn("SMTP não configurado (MAIL_USERNAME/MAIL_FROM vazios). E-mail de resenha não enviado.");
            return;
        }

        String nomeAutor = nomeExibicao(autor.getDisplayName(), autor.getUsername());
        String nomeDest = nomeExibicao(destinatario.getDisplayName(), destinatario.getUsername());
        String tituloLivro = livro.getTitle();
        String nota = formatarNota(resenha.getRating());
        String linkLivro = frontendUrl.replaceAll("/+$", "") + "/livro/" + livro.getId();

        StringBuilder corpo = new StringBuilder();
        corpo.append("Olá, ").append(nomeDest).append("!\n\n");
        corpo.append(nomeAutor).append(" (@").append(autor.getUsername())
                .append(") publicou uma nova resenha na Estante:\n\n");
        corpo.append("Livro: ").append(tituloLivro).append("\n");
        corpo.append("Nota: ").append(nota).append("\n\n");

        if (Boolean.TRUE.equals(resenha.getContainsSpoilers())) {
            corpo.append("Esta resenha está marcada com spoiler. Acesse a página do livro para ler.\n\n");
        } else if (resenha.getText() != null && !resenha.getText().isBlank()) {
            corpo.append("\"").append(resumirTexto(resenha.getText().trim())).append("\"\n\n");
        }

        corpo.append("Ver na Estante: ").append(linkLivro).append("\n");

        String assunto = sanitizarCabecalho("Nova resenha de " + nomeAutor + ": " + tituloLivro);
        enviar(remetente, destinatario.getEmail(), assunto, corpo.toString());
    }

    public void enviarDenuncia(User admin, DenunciaEvent evento) {
        if (admin.getEmail() == null || admin.getEmail().isBlank()) {
            return;
        }
        String remetente = resolverRemetente();
        if (remetente == null) {
            log.warn("SMTP não configurado (MAIL_USERNAME/MAIL_FROM vazios). E-mail de denúncia não enviado.");
            return;
        }

        String dataFormatada;
        try {
            dataFormatada = DATA_FMT.format(Instant.parse(evento.createdAt()));
        } catch (Exception e) {
            dataFormatada = evento.createdAt();
        }

        String nomeAdmin = nomeExibicao(admin.getDisplayName(), admin.getUsername());
        String nomeDenunciante = nomeExibicao(evento.reporterDisplayName(), evento.reporterUsername());
        String nomeDenunciado = nomeExibicao(evento.reportedDisplayName(), evento.reportedUsername());

        StringBuilder corpo = new StringBuilder();
        corpo.append("Olá, ").append(nomeAdmin).append(".\n\n");
        corpo.append("Uma nova denúncia de usuário foi registrada na Estante.\n\n");
        corpo.append("Data/hora: ").append(dataFormatada).append("\n\n");
        corpo.append("--- Usuário denunciado ---\n");
        corpo.append("ID: ").append(evento.reportedId()).append("\n");
        corpo.append("Nome: ").append(nomeDenunciado).append("\n");
        corpo.append("Username: @").append(evento.reportedUsername()).append("\n");
        corpo.append("E-mail: ").append(evento.reportedEmail()).append("\n\n");
        corpo.append("--- Denunciante ---\n");
        corpo.append("ID: ").append(evento.reporterId()).append("\n");
        corpo.append("Nome: ").append(nomeDenunciante).append("\n");
        corpo.append("Username: @").append(evento.reporterUsername()).append("\n");
        corpo.append("E-mail: ").append(evento.reporterEmail()).append("\n\n");
        corpo.append("--- Motivo informado ---\n");
        corpo.append(evento.reason()).append("\n\n");
        corpo.append("Painel administrativo: ")
                .append(frontendUrl.replaceAll("/+$", "")).append("/admin\n");

        String assunto = sanitizarCabecalho("[Estante] Denúncia contra @" + evento.reportedUsername());
        enviar(remetente, admin.getEmail(), assunto, corpo.toString());
    }

    private void enviar(String from, String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("E-mail enviado para '{}' | assunto='{}'", to, subject);
        } catch (MailException e) {
            log.error("Falha ao enviar e-mail para '{}': {}", to, e.getMessage());
        }
    }

    private String resolverRemetente() {
        if (mailFrom != null && !mailFrom.isBlank()) {
            return mailFrom.trim();
        }
        if (mailUsername != null && !mailUsername.isBlank()) {
            return mailUsername.trim();
        }
        return null;
    }

    private String nomeExibicao(String displayName, String username) {
        return (displayName != null && !displayName.isBlank()) ? displayName.trim() : username;
    }

    private String formatarNota(Integer rating) {
        if (rating == null) {
            return "Sem nota";
        }
        if (rating % 2 == 0) {
            return (rating / 2) + "/5 estrelas";
        }
        return String.format(Locale.forLanguageTag("pt-BR"), "%.1f/5 estrelas", rating / 2.0);
    }

    private String resumirTexto(String texto) {
        if (texto.length() <= MAX_PREVIEW_LENGTH) {
            return texto;
        }
        return texto.substring(0, MAX_PREVIEW_LENGTH) + "...";
    }

    private String sanitizarCabecalho(String texto) {
        return texto.replace('\r', ' ').replace('\n', ' ').trim();
    }
}