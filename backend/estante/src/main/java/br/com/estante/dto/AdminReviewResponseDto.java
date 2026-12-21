package br.com.estante.dto;

import br.com.estante.entity.Book;
import br.com.estante.entity.Review;
import br.com.estante.entity.User;
import java.time.Instant;

public record AdminReviewResponseDto(
        Long id,
        Long userId,
        String username,
        String userDisplayName,
        String userAvatarUrl,
        Long bookId,
        String bookTitle,
        Integer rating,
        String text,
        Boolean containsSpoilers,
        Instant createdAt
) {
    public static AdminReviewResponseDto from(Review r, User user, Book book) {
        return new AdminReviewResponseDto(
                r.getId(),
                r.getUserId(),
                user != null ? user.getUsername() : "removido",
                user != null ? (user.getDisplayName() != null ? user.getDisplayName() : user.getUsername()) : "Usuário removido",
                user != null ? user.getAvatarUrl() : null,
                r.getBookId(),
                book != null ? book.getTitle() : "Livro #" + r.getBookId(),
                r.getRating(),
                r.getText(),
                Boolean.TRUE.equals(r.getContainsSpoilers()),
                r.getCreatedAt()
        );
    }
}