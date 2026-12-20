package br.com.estante.service;

import br.com.estante.entity.Book;
import br.com.estante.entity.Follow;
import br.com.estante.entity.Review;
import br.com.estante.entity.User;
import br.com.estante.entity.enums.Role;
import br.com.estante.event.DenunciaEvent;
import br.com.estante.repository.BookRepository;
import br.com.estante.repository.FollowRepository;
import br.com.estante.repository.ReviewRepository;
import br.com.estante.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacaoEmailService {

    private final ReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final EmailService emailService;

    public void notificarNovaResenha(Long actorId, Long reviewId) {
        Review review = reviewRepository.findById(reviewId).orElse(null);
        if (review == null) {
            log.info("Resenha {} não encontrada (possivelmente removida antes do envio de e-mail).", reviewId);
            return;
        }

        User autor = userRepository.findById(actorId).orElse(null);
        Book livro = bookRepository.findById(review.getBookId()).orElse(null);
        if (autor == null || livro == null) {
            return;
        }

        Set<Long> followerIds = followRepository.findAllByFollowingId(actorId).stream()
                .map(Follow::getFollowerId)
                .filter(id -> !id.equals(actorId))
                .collect(Collectors.toSet());

        if (followerIds.isEmpty()) {
            return;
        }

        List<User> seguidoresAtivos = userRepository.findAllById(followerIds).stream()
                .filter(u -> Boolean.TRUE.equals(u.getEnabled()))
                .toList();

        for (User seguidor : seguidoresAtivos) {
            emailService.enviarNovaResenha(seguidor, autor, livro, review);
        }
    }

    public void notificarDenuncia(DenunciaEvent evento) {
        List<User> admins = userRepository.findAllByRoleAndEnabledTrue(Role.ADMIN);
        if (admins.isEmpty()) {
            log.warn("Nenhum ADMIN ativo encontrado para receber a denúncia contra @{}.", evento.reportedUsername());
            return;
        }

        for (User admin : admins) {
            emailService.enviarDenuncia(admin, evento);
        }
    }
}