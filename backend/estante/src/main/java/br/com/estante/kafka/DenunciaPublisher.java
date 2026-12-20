package br.com.estante.kafka;

import br.com.estante.config.KafkaTopicConfig;
import br.com.estante.event.DenunciaEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DenunciaPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publicar(DenunciaEvent evento) {
        kafkaTemplate.send(
                KafkaTopicConfig.TOPICO_DENUNCIAS,
                String.valueOf(evento.reportedId()),
                evento.toMensagem()
        );
    }
}