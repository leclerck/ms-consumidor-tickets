package cl.duoc.ejemplo.ms.consumidor.tickets.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resultado de consumir manualmente los mensajes pendientes de la cola principal.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConsumeResultDto {

	/** Mensajes guardados en Oracle y confirmados (ack). */
	private int stored;

	/** Mensajes con la palabra "error", rechazados y enviados a la DLQ. */
	private int sentToDlq;

	/** Mensajes que fallaron al guardarse; se devolvieron a la cola y se detuvo el proceso. */
	private int failed;

	/** Mensajes que quedan en la cola principal tras la ejecucion. */
	private long remainingInQueue;

	private String detail;
}
