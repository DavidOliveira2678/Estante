package br.com.estante.controller;

import br.com.estante.dto.ReviewCommentRequestDto;
import br.com.estante.dto.ReviewCommentResponseDto;
import br.com.estante.entity.enums.Role;
import br.com.estante.security.UserDetailsImplementation;
import br.com.estante.service.ReviewCommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final ReviewCommentService commentService;

    @PutMapping("/{id}")
    public ReviewCommentResponseDto update(@AuthenticationPrincipal UserDetailsImplementation principal,
                                           @PathVariable Long id,
                                           @Valid @RequestBody ReviewCommentRequestDto request) {
        return commentService.update(principal.getUser().getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserDetailsImplementation principal, @PathVariable Long id) {
        boolean isAdmin = principal.getUser().getRole() == Role.ADMIN;
        commentService.delete(principal.getUser().getId(), isAdmin, id);
    }
}