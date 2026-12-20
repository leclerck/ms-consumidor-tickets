package cl.duoc.ejemplo.ms.consumidor.tickets.config;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.ejemplo.ms.consumidor.tickets.controller.MessageController;
import cl.duoc.ejemplo.ms.consumidor.tickets.dto.ConsumeResultDto;
import cl.duoc.ejemplo.ms.consumidor.tickets.service.TicketMessageConsumerService;

@WebMvcTest(MessageController.class)
@Import(SecurityConfig.class)
class SecurityConfigTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private TicketMessageConsumerService consumerService;

	@MockBean
	private JwtDecoder jwtDecoder;

	@Test
	void whenUnauthenticated_thenReturnsUnauthorized() throws Exception {
		mockMvc.perform(post("/messages/consume"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void whenHealthEndpointWithoutToken_thenNotBlockedBySecurity() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(result -> org.junit.jupiter.api.Assertions.assertNotEquals(401,
						result.getResponse().getStatus()));
	}

	@Test
	void whenAuthenticatedWithJwt_thenReturnsOk() throws Exception {
		when(consumerService.consumePending()).thenReturn(ConsumeResultDto.builder().build());

		mockMvc.perform(post("/messages/consume").with(jwt()))
				.andExpect(status().isOk());
	}
}
