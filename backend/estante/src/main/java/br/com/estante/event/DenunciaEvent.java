package br.com.estante.event;

import tools.jackson.databind.json.JsonMapper;

public record DenunciaEvent(
        Long reporterId,
        String reporterUsername,
        String reporterDisplayName,
        String reporterEmail,
        Long reportedId,
        String reportedUsername,
        String reportedDisplayName,
        String reportedEmail,
        String reason,
        String createdAt
) {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    public String toMensagem() {
        return MAPPER.writeValueAsString(this);
    }

    public static DenunciaEvent fromMensagem(String mensagem) {
        return MAPPER.readValue(mensagem, DenunciaEvent.class);
    }
}