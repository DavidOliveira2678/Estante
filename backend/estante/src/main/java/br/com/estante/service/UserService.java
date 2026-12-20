package br.com.estante.service;

import br.com.estante.dto.UpdateProfileRequestDto;
import br.com.estante.dto.UserResponseDto;
import br.com.estante.entity.User;
import br.com.estante.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AvatarStorageService avatarStorageService;

    @Transactional(readOnly = true)
    public UserResponseDto getById(Long id) {
        return UserResponseDto.from(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public UserResponseDto getByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        return UserResponseDto.from(user);
    }

    @Transactional
    public UserResponseDto updateProfile(Long userId, UpdateProfileRequestDto request) {
        User user = findOrThrow(userId);
        if (request.displayName() != null) user.setDisplayName(request.displayName());
        if (request.bio() != null) user.setBio(request.bio());
        return UserResponseDto.from(userRepository.save(user));
    }

    @Transactional
    public UserResponseDto updateAvatar(Long userId, MultipartFile file) {
        User user = findOrThrow(userId);
        String oldAvatarUrl = user.getAvatarUrl();
        String newAvatarUrl = avatarStorageService.store(file);

        try {
            user.setAvatarUrl(newAvatarUrl);
            User saved = userRepository.saveAndFlush(user);
            if (oldAvatarUrl != null && !oldAvatarUrl.equals(newAvatarUrl)) {
                avatarStorageService.deleteByUrlAfterCommit(oldAvatarUrl);
            }
            return UserResponseDto.from(saved);
        } catch (RuntimeException e) {
            avatarStorageService.deleteByUrlNow(newAvatarUrl);
            throw e;
        }
    }

    @Transactional
    public UserResponseDto removeAvatar(Long userId) {
        User user = findOrThrow(userId);
        String oldAvatarUrl = user.getAvatarUrl();
        user.setAvatarUrl(null);
        User saved = userRepository.save(user);
        avatarStorageService.deleteByUrlAfterCommit(oldAvatarUrl);
        return UserResponseDto.from(saved);
    }

    private User findOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }

    @Transactional(readOnly = true)
    public Page<UserResponseDto> search(String q, Pageable pageable) {
        String termo = q.trim();
        return userRepository
                .findByUsernameContainingIgnoreCaseOrDisplayNameContainingIgnoreCase(termo, termo, pageable)
                .map(UserResponseDto::from);
    }
}