package cl.jonnattan.emulator.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import cl.jonnattan.emulator.dto.neighbour.NeighbourRequestDTO;
import cl.jonnattan.emulator.interfaces.INeighbours;
import cl.jonnattan.emulator.utils.EmulatorException;

@ExtendWith(MockitoExtension.class)
class NeighbourControllerTest {

	private static final String BODY = "{\"imei\":\"abc\",\"kem_ct\":\"Y3Q=\",\"key_id\":\"k1\",\"name\":\"n\"}";

	@Mock
	private INeighbours neighbourService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new NeighbourController(neighbourService)).build();
	}

	@Test
	void save_mapeaKemCtYKeyId_retorna201() throws Exception {
		when(neighbourService.saveNeighbour(any(NeighbourRequestDTO.class))).thenAnswer(inv -> {
			NeighbourRequestDTO dto = inv.getArgument(0);
			return "Y3Q=".equals(dto.getKemCt()) && "k1".equals(dto.getKeyId());
		});

		mockMvc.perform(post("/save").contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isCreated());
	}

	@Test
	void save_kemInvalido_retorna400() throws Exception {
		when(neighbourService.saveNeighbour(any(NeighbourRequestDTO.class)))
				.thenThrow(new EmulatorException("x", "400"));

		mockMvc.perform(post("/save").contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isBadRequest());
	}
}
