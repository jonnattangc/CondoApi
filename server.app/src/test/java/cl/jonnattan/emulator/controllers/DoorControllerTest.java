package cl.jonnattan.emulator.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.jonnattan.emulator.dto.door.DoorRequestDTO;
import cl.jonnattan.emulator.dto.door.DoorResponseDTO;
import cl.jonnattan.emulator.interfaces.IDoors;
import cl.jonnattan.emulator.services.SignedRequest;
import cl.jonnattan.emulator.utils.EmulatorException;

@ExtendWith(MockitoExtension.class)
class DoorControllerTest {

	private static final String BODY = "{\"imei\":\"abc\",\"iddoor\":0}";

	@Mock
	private IDoors doorService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new DoorController(doorService, new ObjectMapper())).build();
	}

	@Test
	void open_pasaBodyCrudoYCabecerasAlServicio() throws Exception {
		DoorResponseDTO ok = new DoorResponseDTO();
		ok.setOpened(Boolean.TRUE);
		when(doorService.openDoor(any(DoorRequestDTO.class), eq("Basic t"), any(SignedRequest.class))).thenReturn(ok);

		mockMvc.perform(post("/door/open").contentType(MediaType.APPLICATION_JSON).content(BODY)
				.header("Authorization", "Basic t").header("X-Device-Hash", "h").header("X-Timestamp", "1")
				.header("X-Nonce", "n").header("X-Signature", "s")).andExpect(status().isOk());

		ArgumentCaptor<SignedRequest> captor = ArgumentCaptor.forClass(SignedRequest.class);
		verify(doorService).openDoor(any(DoorRequestDTO.class), eq("Basic t"), captor.capture());
		org.junit.jupiter.api.Assertions.assertEquals(BODY, new String(captor.getValue().body()));
		org.junit.jupiter.api.Assertions.assertEquals("/door/open", captor.getValue().candidatePaths().get(0));
		org.junit.jupiter.api.Assertions.assertEquals("h", captor.getValue().deviceHash());
	}

	@Test
	void open_firmaRechazada_retorna401() throws Exception {
		when(doorService.openDoor(any(DoorRequestDTO.class), any(), any(SignedRequest.class)))
				.thenThrow(new EmulatorException("x", "401"));

		mockMvc.perform(post("/door/open").contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void open_jsonInvalido_retorna400() throws Exception {
		mockMvc.perform(post("/door/open").contentType(MediaType.APPLICATION_JSON).content("no-json"))
				.andExpect(status().isBadRequest());
	}
}
