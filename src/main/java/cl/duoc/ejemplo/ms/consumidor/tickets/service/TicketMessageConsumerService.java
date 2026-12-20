package cl.duoc.ejemplo.ms.consumidor.tickets.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;

import cl.duoc.ejemplo.ms.consumidor.tickets.dto.ConsumeResultDto;
import cl.duoc.ejemplo.ms.consumidor.tickets.entity.TicketMessage;
import cl.duoc.ejemplo.ms.consumidor.tickets.repository.TicketMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Consumo manual de la cola principal (sin listener automatico). Cada llamada
 * a {@link #consumePending()} lee todos los mensajes pendientes, uno a uno y
 * con ack manual:
 * <ul>
 * <li>Mensaje normal: se guarda en Oracle y se confirma (ack).</li>
 * <li>Mensaje con la palabra "error": se rechaza sin reencolar, por lo que
 * RabbitMQ lo mueve a la DLQ. No se guarda en Oracle.</li>
 * <li>Fallo al guardar: el mensaje vuelve a la cola y el proceso se detiene.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TicketMessageConsumerService {

	static final String ERROR_KEYWORD = "error";

	private final RabbitTemplate rabbitTemplate;
	private final TicketMessageRepository ticketMessageRepository;

	@Value("${app.rabbitmq.queue}")
	private String queueName;

	public ConsumeResultDto consumePending() {
		return rabbitTemplate.execute(this::drainQueue);
	}

	private ConsumeResultDto drainQueue(Channel channel) throws Exception {
		int stored = 0;
		int sentToDlq = 0;
		int failed = 0;
		String detail = null;

		GetResponse response;
		while ((response = channel.basicGet(queueName, false)) != null) {
			long deliveryTag = response.getEnvelope().getDeliveryTag();
			String body = new String(response.getBody(), StandardCharsets.UTF_8);

			if (body.toLowerCase(Locale.ROOT).contains(ERROR_KEYWORD)) {
				log.warn("Mensaje con '{}' rechazado, se envia a la DLQ: {}", ERROR_KEYWORD, body);
				channel.basicReject(deliveryTag, false);
				sentToDlq++;
				continue;
			}

			try {
				TicketMessage saved = ticketMessageRepository
						.save(TicketMessage.builder().queueName(queueName).payload(body).build());
				channel.basicAck(deliveryTag, false);
				stored++;
				log.info("Mensaje guardado en Oracle (TICKET_MESSAGE id={})", saved.getId());
			} catch (Exception e) {
				// Devolver a la cola y detenerse: reintentar en el mismo ciclo lo haría entrar en un bucle infinito.
				log.error("No se pudo guardar el mensaje en Oracle, se devuelve a la cola: {}", e.getMessage());
				channel.basicNack(deliveryTag, false, true);
				failed++;
				detail = "Error al guardar en Oracle: " + e.getMessage();
				break;
			}
		}

		long remaining = channel.messageCount(queueName);
		return ConsumeResultDto.builder().stored(stored).sentToDlq(sentToDlq).failed(failed)
				.remainingInQueue(remaining).detail(detail).build();
	}
}
