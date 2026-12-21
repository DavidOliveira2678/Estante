package br.com.estante.dto;

import br.com.estante.entity.User;
import br.com.estante.entity.enums.Role;
import java.time.Instant;

public record AdminUserResponseDto(
        Long id,
        String username,
        String email,
        String displayName,
        String avatarUrl,
        Role role,
        Boolean enabled,
        Instant createdAt
) {
    public static AdminUserResponseDto from(User u) {
        return new AdminUserResponseDto(
                u.getId(),
                u.getUsername(),
                u.getEmail(),
                u.getDisplayName(),
                u.getAvatarUrl(),
                u.getRole(),
                u.getEnabled(),
                u.getCreatedAt()
        );
    }
}