package br.com.estante.dto;

import br.com.estante.entity.User;
import br.com.estante.entity.enums.Role;
import java.time.Instant;

public record UserResponseDto(
        Long id,
        String username,
        String displayName,
        String bio,
        String avatarUrl,
        Instant createdAt,
        Role role,
        Boolean enabled
) {
    public static UserResponseDto from(User u) {
        return new UserResponseDto(
                u.getId(),
                u.getUsername(),
                u.getDisplayName(),
                u.getBio(),
                u.getAvatarUrl(),
                u.getCreatedAt(),
                u.getRole(),
                u.getEnabled()
        );
    }
}