package cl.duoc.ejemplo.ms.consumidor.tickets.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.ChannelCallback;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Envelope;
import com.rabbitmq.client.GetResponse;

import cl.duoc.ejemplo.ms.consumidor.tickets.dto.ConsumeResultDto;
import cl.duoc.ejemplo.ms.consumidor.tickets.entity.TicketMessage;
import cl.duoc.ejemplo.ms.consumidor.tickets.repository.TicketMessageRepository;

@ExtendWith(MockitoExtension.class)
class TicketMessageConsumerServiceTest {

	private static final String QUEUE = "ticket.created.queue";

	@Mock
	private RabbitTemplate rabbitTemplate;

	@Mock
	private TicketMessageRepository repository;

	@Mock
	private Channel channel;

	private TicketMessageConsumerService service;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() throws Exception {
		service = new TicketMessageConsumerService(rabbitTemplate, repository);
		ReflectionTestUtils.setField(service, "queueName", QUEUE);
		when(rabbitTemplate.execute(any(ChannelCallback.class)))
				.thenAnswer(inv -> ((ChannelCallback<Object>) inv.getArgument(0)).doInRabbit(channel));
	}

	private GetResponse response(long tag, String body) {
		return new GetResponse(new Envelope(tag, false, "ticket.exchange", "ticket.created"), null,
				body.getBytes(StandardCharsets.UTF_8), 0);
	}

	@Test
	void whenQueueIsEmpty_thenNothingProcessed() throws Exception {
		when(channel.basicGet(QUEUE, false)).thenReturn(null);
		when(channel.messageCount(QUEUE)).thenReturn(0L);

		ConsumeResultDto result = service.consumePending();

		assertEquals(0, result.getStored());
		assertEquals(0, result.getSentToDlq());
		assertEquals(0, result.getFailed());
		verify(repository, never()).save(any());
	}

	@Test
	void whenNormalAndErrorMessages_thenStoresNormalAndRejectsError() throws Exception {
		String ok = "{\"eventName\":\"Concierto\"}";
		String bad = "{\"eventName\":\"error test\"}";
		when(channel.basicGet(QUEUE, false)).thenReturn(response(1, ok), response(2, bad), null);
		when(channel.messageCount(QUEUE)).thenReturn(0L);
		when(repository.save(any(TicketMessage.class))).thenAnswer(inv -> inv.getArgument(0));

		ConsumeResultDto result = service.consumePending();

		assertEquals(1, result.getStored());
		assertEquals(1, result.getSentToDlq());
		assertEquals(0, result.getFailed());

		ArgumentCaptor<TicketMessage> captor = ArgumentCaptor.forClass(TicketMessage.class);
		verify(repository).save(captor.capture());
		assertEquals(QUEUE, captor.getValue().getQueueName());
		assertEquals(ok, captor.getValue().getPayload());

		verify(channel).basicAck(1L, false);
		verify(channel).basicReject(2L, false);
	}

	@Test
	void whenSaveFails_thenRequeuesAndStops() throws Exception {
		when(channel.basicGet(QUEUE, false)).thenReturn(response(1, "{\"a\":1}"));
		when(channel.messageCount(QUEUE)).thenReturn(1L);
		when(repository.save(any(TicketMessage.class))).thenThrow(new RuntimeException("db down"));

		ConsumeResultDto result = service.consumePending();

		assertEquals(0, result.getStored());
		assertEquals(1, result.getFailed());
		assertEquals(1L, result.getRemainingInQueue());
		assertNotNull(result.getDetail());
		verify(channel).basicNack(1L, false, true);
		verify(channel, never()).basicAck(anyLong(), anyBoolean());
	}
}
