package cl.duoc.ejemplo.ms.consumidor.tickets.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de RabbitMQ: cola principal con dead-letter exchange hacia una DLQ.
 */
@Configuration
public class RabbitConfig {

	@Value("${app.rabbitmq.exchange}")
	private String exchangeName;

	@Value("${app.rabbitmq.routing-key}")
	private String routingKey;

	@Value("${app.rabbitmq.queue}")
	private String queueName;

	@Value("${app.rabbitmq.dlx}")
	private String dlxName;

	@Value("${app.rabbitmq.dlq-routing-key}")
	private String dlqRoutingKey;

	@Value("${app.rabbitmq.dlq}")
	private String dlqName;

	@Bean
	public DirectExchange ticketExchange() {
		return new DirectExchange(exchangeName, true, false);
	}

	@Bean
	public DirectExchange ticketDeadLetterExchange() {
		return new DirectExchange(dlxName, true, false);
	}

	@Bean
	public Queue ticketQueue() {
		return QueueBuilder.durable(queueName)
				.deadLetterExchange(dlxName)
				.deadLetterRoutingKey(dlqRoutingKey)
				.build();
	}

	@Bean
	public Queue ticketDeadLetterQueue() {
		return QueueBuilder.durable(dlqName).build();
	}

	@Bean
	public Binding ticketBinding() {
		return BindingBuilder.bind(ticketQueue()).to(ticketExchange()).with(routingKey);
	}

	@Bean
	public Binding ticketDeadLetterBinding() {
		return BindingBuilder.bind(ticketDeadLetterQueue()).to(ticketDeadLetterExchange()).with(dlqRoutingKey);
	}

	@Bean
	public MessageConverter jsonMessageConverter() {
		return new Jackson2JsonMessageConverter();
	}
}
