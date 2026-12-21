package cl.jonnattan.emulator.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.jonnattan.emulator.dto.ErrorData;
import cl.jonnattan.emulator.interfaces.ICard;
import cl.jonnattan.emulator.interfaces.IConfigurations;
import cl.jonnattan.emulator.interfaces.IEdr;
import cl.jonnattan.emulator.interfaces.IEdrExternal;
import cl.jonnattan.emulator.interfaces.IEdrExternal.RespuestaExterna;
import cl.jonnattan.emulator.interfaces.IPrm;
import cl.jonnattan.emulator.interfaces.ITransactions;
import cl.jonnattan.emulator.interfaces.ITrm;
import cl.jonnattan.emulator.utils.ConfException;
import cl.jonnattan.emulator.utils.EmulatorException;
import cl.jonnattan.emulator.enums.TypeResponse;

@ExtendWith(MockitoExtension.class)
class EdrControllerTest {

	@Mock
	private IEdr edrService;
	@Mock
	private IConfigurations configService;
	@Mock
	private ICard cardService;
	@Mock
	private ITransactions transactionService;
	@Mock
	private ITrm trmService;
	@Mock
	private IPrm prmService;
	@Mock
	private IEdrExternal edrExternal;
	@Mock
	private ObjectMapper objectMapper;

	@InjectMocks
	private EdrController controller;

	private MultiValueMap<String, String> headers() {
		MultiValueMap<String, String> h = new LinkedMultiValueMap<>();
		h.put("realm", Collections.singletonList("test"));
		return h;
	}

	@Test
	void handleNonBrowserSubmissions_retornaOk() {
		ResponseEntity<Object> rsp = controller.handleNonBrowserSubmissions(headers());
		assertEquals(HttpStatus.OK, rsp.getStatusCode());
	}

	@Test
	void loginTicket_ok_retornaOK() throws Exception {
		when(edrService.loginEdr(any())).thenReturn("TOKEN");
		assertEquals(HttpStatus.OK, controller.loginTicket(headers()).getStatusCode());
	}

	@Test
	void loginTicket_emulatorException_retornaConflict() throws Exception {
		when(edrService.loginEdr(any())).thenThrow(new EmulatorException("err"));
		assertEquals(HttpStatus.CONFLICT, controller.loginTicket(headers()).getStatusCode());
	}

	@Test
	void loginJunaeb_confException_retornaStatusDeExcepcion() throws Exception {
		doThrow(new ConfException("x", "503", TypeResponse.HTTP_RESPONSE_503)).when(configService)
				.evaluateEndpoint(anyString());
		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, controller.loginJunaeb(headers()).getStatusCode());
	}

	@Test
	void loginSwt_cuerpoFormulario_pasaCredencialesAlServicio() throws Exception {
		when(edrService.loginEdr(any())).thenReturn("wrap_access_token=T");
		ResponseEntity<Object> rsp = controller.loginSwt("wrap_name=john&wrap_password=pwd&realm=R", new HttpHeaders());

		ArgumentCaptor<MultiValueMap<String, String>> captor = ArgumentCaptor.forClass(MultiValueMap.class);
		verify(edrService).loginEdr(captor.capture());
		assertEquals("john", captor.getValue().getFirst("wrap_name"));
		assertEquals("pwd", captor.getValue().getFirst("wrap_password"));
		assertEquals(HttpStatus.OK, rsp.getStatusCode());
	}

	@Test
	void connectToken_retornaAccessToken() throws Exception {
		when(edrExternal.generarAccessToken()).thenReturn(Map.of("access_token", "T", "expires_in", 3600));
		ResponseEntity<Object> rsp = controller.connectToken("grant_type=client_credentials");
		assertEquals(HttpStatus.OK, rsp.getStatusCode());
	}

	@Test
	void connectToken_emulatorException_retornaConflictConMensaje() throws Exception {
		when(edrExternal.generarAccessToken()).thenThrow(new EmulatorException("Error ejecutando servicio EDR"));

		ResponseEntity<Object> rsp = controller.connectToken("grant_type=client_credentials");

		assertEquals(HttpStatus.CONFLICT, rsp.getStatusCode());
		ErrorData error = (ErrorData) rsp.getBody();
		assertEquals("Error ejecutando servicio EDR", error.getMessage());
		verify(configService).evaluateEndpoint("/connect/token");
	}

	@Test
	void enrollment_respondeCreated() {
		ResponseEntity<Object> rsp = controller.deviceEnroll(null, new HttpHeaders());
		assertEquals(HttpStatus.CREATED, rsp.getStatusCode());
	}

	@Test
	void mfaValidate_usaEstadoDelServicio() throws Exception {
		when(edrExternal.validarMfa(any())).thenReturn(new RespuestaExterna(HttpStatus.BAD_REQUEST, Map.of()));
		assertEquals(HttpStatus.BAD_REQUEST, controller.mfaValidate("{}").getStatusCode());
	}

	@Test
	void mfaRequest_usaCuerpoDelServicio() throws Exception {
		when(edrExternal.solicitarMfa(any())).thenReturn(new RespuestaExterna(HttpStatus.OK, Map.of("data", Map.of())));
		ResponseEntity<Object> rsp = controller.mfaRequest("{\"rut\":\"1-9\",\"product\":\"TRT\"}");
		assertEquals(HttpStatus.OK, rsp.getStatusCode());
		assertTrue(rsp.getBody() instanceof Map);
	}

	@Test
	void reverseStatus_usaIdDeLaRuta() {
		ResponseEntity<Object> rsp = controller.reverseStatus(new org.springframework.mock.web.MockHttpServletRequest("GET", "/emulator/edr/pay/ptm/v1/voids/status/abc"));
		assertEquals(HttpStatus.OK, rsp.getStatusCode());
		assertTrue(String.valueOf(rsp.getBody()).contains("abc"));
	}
}
