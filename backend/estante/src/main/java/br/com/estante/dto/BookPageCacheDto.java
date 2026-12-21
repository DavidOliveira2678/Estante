package br.com.estante.dto;

import java.util.List;

public record BookPageCacheDto(List<BookResponseDto> content, long totalElements) {
}