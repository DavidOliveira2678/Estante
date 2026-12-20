package br.com.estante.kafka;

import br.com.estante.config.KafkaTopicConfig;
import br.com.estante.event.DenunciaEvent;
import br.com.estante.service.NotificacaoEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DenunciaConsumer {

    private final NotificacaoEmailService notificacaoEmailService;

    @KafkaListener(topics = KafkaTopicConfig.TOPICO_DENUNCIAS, groupId = "estante-email")
    public void consumir(String mensagem) {
        log.info("Processando denúncia recebida do Kafka.");
        DenunciaEvent evento = DenunciaEvent.fromMensagem(mensagem);
        notificacaoEmailService.notificarDenuncia(evento);
    }
}