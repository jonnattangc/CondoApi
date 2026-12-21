package cl.jonnattan.emulator.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.jonnattan.emulator.daos.IDaoCard;
import cl.jonnattan.emulator.utils.EmulatorException;

@ExtendWith(MockitoExtension.class)
class EdrExternalServiceTest {

	@Mock
	private IDaoCard cardRepository;

	@Mock
	private ObjectMapper objectMapper;

	@InjectMocks
	private EdrExternalService service;

	@Test
	void generarAccessToken_retornaTokenEmulado() throws Exception {
		Map<String, Object> response = service.generarAccessToken();

		assertNotNull(response.get("access_token"));
		assertEquals(3600, response.get("expires_in"));
		assertEquals("Bearer", response.get("token_type"));
	}

	@Test
	void detalleTarjeta_errorInesperado_lanzaEmulatorExceptionConMensajePredeterminado() {
		when(cardRepository.findByCardNumber("1234567890")).thenThrow(new IllegalStateException("falla"));

		EmulatorException exception = assertThrows(EmulatorException.class,
				() -> service.detalleTarjeta("1234567890"));

		assertEquals("Error ejecutando servicio EDR", exception.getMessage());
		assertEquals("-1", exception.getCode());
	}
}
