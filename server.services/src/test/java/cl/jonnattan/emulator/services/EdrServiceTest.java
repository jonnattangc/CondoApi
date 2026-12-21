package cl.jonnattan.emulator.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.jonnattan.emulator.User;
import cl.jonnattan.emulator.daos.IDaoUser;
import cl.jonnattan.emulator.interfaces.IUtilities;
import cl.jonnattan.emulator.utils.EmulatorException;

@ExtendWith(MockitoExtension.class)
class EdrServiceTest {

	@Mock
	private ObjectMapper objectMapper;
	@Mock
	private IDaoUser userRepository;
	@Mock
	private IUtilities util;

	@InjectMocks
	private EdrService service;

	private MultiValueMap<String, String> credenciales(String realm) {
		MultiValueMap<String, String> h = new LinkedMultiValueMap<>();
		h.put("wrap_name", Collections.singletonList("john"));
		h.put("wrap_password", Collections.singletonList("pwd"));
		if (realm != null) {
			h.put("realm", Collections.singletonList(realm));
		}
		return h;
	}

	@Test
	void loginEdr_usuarioExistente_actualizaTokenYDevuelveTicket() throws Exception {
		when(objectMapper.writeValueAsString(any())).thenReturn("{}");
		when(util.SHA256(any())).thenReturn("HASH-TOKEN");
		User existing = new User();
		existing.setId(1L);
		when(userRepository.findByNameUserAndPassword("john", "pwd")).thenReturn(existing);

		String result = service.loginEdr(credenciales("EMULATOR-REALM"));

		assertTrue(result.startsWith("wrap_access_token=HASH-TOKEN&wrap_access_token_expires_in="));
		verify(userRepository).save(existing);
	}

	@Test
	void loginEdr_usuarioNoExiste_creaUsuario() throws Exception {
		when(objectMapper.writeValueAsString(any())).thenReturn("{}");
		when(util.SHA256(any())).thenReturn("HASH");
		when(userRepository.findByNameUserAndPassword(any(), any())).thenReturn(null);

		String result = service.loginEdr(credenciales(null));

		assertNotNull(result);
		verify(userRepository).save(any(User.class));
	}

	@Test
	void loginEdr_sinCredenciales_lanzaEmulatorException() throws Exception {
		when(objectMapper.writeValueAsString(any())).thenReturn("{}");
		MultiValueMap<String, String> vacio = new LinkedMultiValueMap<>();
		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.loginEdr(vacio));
		assertEquals("1222", ex.getCode());
	}

	@Test
	void loginEdr_errorEnProceso_lanzaEmulatorException() throws Exception {
		when(objectMapper.writeValueAsString(any())).thenThrow(new RuntimeException("boom"));
		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.loginEdr(credenciales("x")));
		assertNotNull(ex.getMessage());
	}
}
