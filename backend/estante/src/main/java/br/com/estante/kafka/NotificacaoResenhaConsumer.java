package br.com.estante.kafka;

import br.com.estante.config.KafkaTopicConfig;
import br.com.estante.entity.enums.ActivityType;
import br.com.estante.event.AtividadeEvent;
import br.com.estante.service.NotificacaoEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificacaoResenhaConsumer {

    private final NotificacaoEmailService notificacaoEmailService;

    @KafkaListener(
            topics = KafkaTopicConfig.TOPICO_ATIVIDADES,
            groupId = "estante-email",
            properties = "auto.offset.reset=latest"
    )
    public void consumir(String mensagem) {
        AtividadeEvent evento = AtividadeEvent.fromMensagem(mensagem);
        if (evento.type() != ActivityType.REVIEW_PUBLISHED) {
            return;
        }
        log.info("Processando envio de e-mail para nova resenha: {}", mensagem);
        notificacaoEmailService.notificarNovaResenha(evento.actorId(), evento.targetId());
    }
}