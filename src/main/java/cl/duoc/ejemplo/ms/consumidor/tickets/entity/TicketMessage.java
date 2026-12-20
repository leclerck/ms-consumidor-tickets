package cl.duoc.ejemplo.ms.consumidor.tickets.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mensaje procesado desde la cola principal de RabbitMQ.
 */
@Entity
@Table(name = "TICKET_MESSAGE")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "QUEUE_NAME", nullable = false, length = 100)
	private String queueName;

	@Lob
	@Column(name = "PAYLOAD", nullable = false)
	private String payload;

	@Column(name = "RECEIVED_AT", nullable = false)
	private Instant receivedAt;

	@PrePersist
	void onCreate() {
		if (receivedAt == null) {
			receivedAt = Instant.now();
		}
	}
}
