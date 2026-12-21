package br.com.estante.service;

import br.com.estante.dto.AdminReviewResponseDto;
import br.com.estante.dto.AdminUserResponseDto;
import br.com.estante.dto.RegisterRequestDto;
import br.com.estante.entity.Book;
import br.com.estante.entity.BookList;
import br.com.estante.entity.Review;
import br.com.estante.entity.User;
import br.com.estante.entity.enums.Role;
import br.com.estante.repository.BookListItemRepository;
import br.com.estante.repository.BookListRepository;
import br.com.estante.repository.BookRepository;
import br.com.estante.repository.FollowRepository;
import br.com.estante.repository.ReviewCommentRepository;
import br.com.estante.repository.ReviewLikeRepository;
import br.com.estante.repository.ReviewRepository;
import br.com.estante.repository.UserBookRepository;
import br.com.estante.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewLikeRepository reviewLikeRepository;
    private final ReviewCommentRepository reviewCommentRepository;
    private final FollowRepository followRepository;
    private final UserBookRepository userBookRepository;
    private final BookListRepository bookListRepository;
    private final BookListItemRepository bookListItemRepository;
    private final BookRepository bookRepository;
    private final BookRatingStatsService statsService;
    private final FeedService feedService;
    private final PasswordEncoder passwordEncoder;
    private final AvatarStorageService avatarStorageService;

    @Transactional(readOnly = true)
    public Page<AdminUserResponseDto> listUsers(String q, Pageable pageable) {
        if (q == null || q.isBlank()) {
            return userRepository.findAll(pageable).map(AdminUserResponseDto::from);
        }
        String termo = q.trim();
        return userRepository
                .findByUsernameContainingIgnoreCaseOrDisplayNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        termo, termo, termo, pageable)
                .map(AdminUserResponseDto::from);
    }

    @Transactional
    public AdminUserResponseDto createAdmin(RegisterRequestDto request) {
        String username = request.username().trim();
        String email = request.email().trim();

        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username já em uso");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email já em uso");
        }

        String displayName = (request.displayName() != null && !request.displayName().isBlank())
                ? request.displayName().trim()
                : username;

        User admin = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .displayName(displayName)
                .role(Role.ADMIN)
                .enabled(true)
                .build();

        return AdminUserResponseDto.from(userRepository.save(admin));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "userById", key = "#targetUserId"),
            @CacheEvict(value = "userByUsername", key = "#result.username().trim().toLowerCase()")
    })
    public AdminUserResponseDto updateStatus(Long adminId, Long targetUserId, boolean enabled) {
        User target = findUserOrThrow(targetUserId);

        if (!enabled) {
            if (adminId.equals(targetUserId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Você não pode desativar sua própria conta");
            }
            if (target.getRole() == Role.ADMIN && userRepository.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é possível desativar o único administrador ativo");
            }
        }

        target.setEnabled(enabled);
        return AdminUserResponseDto.from(userRepository.save(target));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "userById", key = "#targetUserId"),
            @CacheEvict(value = "userByUsername", key = "#result.username().trim().toLowerCase()")
    })
    public AdminUserResponseDto removeAvatar(Long targetUserId) {
        User target = findUserOrThrow(targetUserId);
        String oldAvatarUrl = target.getAvatarUrl();
        target.setAvatarUrl(null);
        User saved = userRepository.save(target);
        avatarStorageService.deleteByUrlAfterCommit(oldAvatarUrl);
        return AdminUserResponseDto.from(saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "userById", key = "#targetUserId"),
            @CacheEvict(value = "userByUsername", allEntries = true)
    })
    public void deleteUser(Long adminId, Long targetUserId) {
        User target = findUserOrThrow(targetUserId);

        if (adminId.equals(targetUserId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Você não pode excluir sua própria conta");
        }
        if (target.getRole() == Role.ADMIN) {
            if (userRepository.countByRole(Role.ADMIN) <= 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é possível excluir o único administrador");
            }
            if (Boolean.TRUE.equals(target.getEnabled()) && userRepository.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é possível excluir o único administrador ativo");
            }
        }

        List<Review> reviews = reviewRepository.findAllByUserId(targetUserId);
        for (Review review : reviews) {
            reviewLikeRepository.deleteByReviewId(review.getId());
            reviewCommentRepository.deleteByReviewId(review.getId());
            reviewRepository.delete(review);
            statsService.removeRating(review.getBookId(), review.getRating());
        }

        reviewLikeRepository.deleteByUserId(targetUserId);
        reviewCommentRepository.deleteByUserId(targetUserId);
        feedService.removerTudoDoUsuario(targetUserId);

        followRepository.deleteByFollowerIdOrFollowingId(targetUserId, targetUserId);
        userBookRepository.deleteByUserId(targetUserId);

        List<BookList> listas = bookListRepository.findByOwnerId(targetUserId);
        if (!listas.isEmpty()) {
            List<Long> listIds = listas.stream().map(BookList::getId).toList();
            bookListItemRepository.deleteByListIdIn(listIds);
            bookListRepository.deleteAll(listas);
        }

        String oldAvatarUrl = target.getAvatarUrl();

        userRepository.delete(target);

        avatarStorageService.deleteByUrlAfterCommit(oldAvatarUrl);
    }

    @Transactional(readOnly = true)
    public Page<AdminReviewResponseDto> listReviews(Pageable pageable) {
        return reviewRepository.findAll(pageable).map(review -> {
            User user = userRepository.findById(review.getUserId()).orElse(null);
            Book book = bookRepository.findById(review.getBookId()).orElse(null);
            return AdminReviewResponseDto.from(review, user, book);
        });
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }
}