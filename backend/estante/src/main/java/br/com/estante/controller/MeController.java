package br.com.estante.controller;

import br.com.estante.dto.UpdateProfileRequestDto;
import br.com.estante.dto.UserResponseDto;
import br.com.estante.security.UserDetailsImplementation;
import br.com.estante.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;

    @GetMapping
    public UserResponseDto me(@AuthenticationPrincipal UserDetailsImplementation principal) {
        return userService.getById(principal.getUser().getId());
    }

    @PutMapping
    public UserResponseDto updateProfile(@AuthenticationPrincipal UserDetailsImplementation principal,
                                         @Valid @RequestBody UpdateProfileRequestDto request) {
        return userService.updateProfile(principal.getUser().getId(), request);
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponseDto uploadAvatar(@AuthenticationPrincipal UserDetailsImplementation principal,
                                        @RequestParam("file") MultipartFile file) {
        return userService.updateAvatar(principal.getUser().getId(), file);
    }

    @DeleteMapping("/avatar")
    public UserResponseDto removeAvatar(@AuthenticationPrincipal UserDetailsImplementation principal) {
        return userService.removeAvatar(principal.getUser().getId());
    }
}