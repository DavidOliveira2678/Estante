package br.com.estante.controller;

import br.com.estante.dto.AdminReviewResponseDto;
import br.com.estante.dto.AdminUserResponseDto;
import br.com.estante.dto.RegisterRequestDto;
import br.com.estante.dto.UpdateUserStatusRequestDto;
import br.com.estante.security.UserDetailsImplementation;
import br.com.estante.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public Page<AdminUserResponseDto> listUsers(
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adminService.listUsers(q, pageable);
    }

    @PostMapping("/admins")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserResponseDto createAdmin(@Valid @RequestBody RegisterRequestDto request) {
        return adminService.createAdmin(request);
    }

    @PatchMapping("/users/{id}/status")
    public AdminUserResponseDto updateStatus(
            @AuthenticationPrincipal UserDetailsImplementation principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequestDto request) {
        return adminService.updateStatus(principal.getUser().getId(), id, request.enabled());
    }

    @DeleteMapping("/users/{id}/avatar")
    public AdminUserResponseDto removeAvatar(@PathVariable Long id) {
        return adminService.removeAvatar(id);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(
            @AuthenticationPrincipal UserDetailsImplementation principal,
            @PathVariable Long id) {
        adminService.deleteUser(principal.getUser().getId(), id);
    }

    @GetMapping("/reviews")
    public Page<AdminReviewResponseDto> listReviews(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adminService.listReviews(pageable);
    }
}