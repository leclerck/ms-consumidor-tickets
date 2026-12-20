package cl.duoc.ejemplo.ms.consumidor.tickets.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.ejemplo.ms.consumidor.tickets.entity.TicketMessage;

public interface TicketMessageRepository extends JpaRepository<TicketMessage, Long> {
}
