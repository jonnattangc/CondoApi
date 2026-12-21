package cl.jonnattan.emulator.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.jonnattan.emulator.Door;
import cl.jonnattan.emulator.daos.IDaoDoor;
import cl.jonnattan.emulator.dto.door.DoorRequestDTO;
import cl.jonnattan.emulator.dto.door.DoorResponseDTO;
import cl.jonnattan.emulator.utils.EmulatorException;

@ExtendWith(MockitoExtension.class)
class DoorServiceTest {

	@Mock
	private IDaoDoor doorRepository;

	@Mock
	private MobileAuthService mobileAuthService;

	@Mock
	private DeviceSignatureService deviceSignatureService;

	@InjectMocks
	private DoorService service;

	private static final String HASH = "a".repeat(64);

	private SignedRequest buildSigned(String deviceHash) {
		return new SignedRequest(deviceHash, "POST", List.of("/door/open"), "1765987200", "AAECAwQFBgcICQoLDA0ODw",
				"c2ln", new byte[0]);
	}

	private DoorRequestDTO buildRequest() {
		DoorRequestDTO request = new DoorRequestDTO();
		request.setImei(HASH);
		request.setIddoor(1);
		request.setName("Puerta principal");
		request.setState(Boolean.TRUE);
		return request;
	}

	@Test
	void openDoor_puertaExistente_actualizaEstadoYRetornaOpened() throws EmulatorException {
		Door existing = new Door();
		existing.setImei(HASH);
		existing.setDoorId(1);
		when(doorRepository.findByImeiAndDoorId(HASH, 1)).thenReturn(existing);

		DoorResponseDTO result = service.openDoor(buildRequest(), "Basic token", buildSigned(HASH));

		assertEquals(Boolean.TRUE, result.getOpened());
		assertEquals(Boolean.TRUE, existing.getState());
		verify(doorRepository).save(existing);
	}

	@Test
	void openDoor_puertaNoExiste_creaNuevaYRetornaOpened() throws EmulatorException {
		when(doorRepository.findByImeiAndDoorId(HASH, 1)).thenReturn(null);

		DoorResponseDTO result = service.openDoor(buildRequest(), "Basic token", buildSigned(HASH));

		assertEquals(Boolean.TRUE, result.getOpened());
		verify(doorRepository).save(any(Door.class));
	}

	@Test
	void openDoor_authInvalida_lanzaEmulatorException() throws EmulatorException {
		doThrow(new EmulatorException("Token de autorización inválido", "401")).when(mobileAuthService)
				.validate("Basic invalido");

		EmulatorException ex = assertThrows(EmulatorException.class,
				() -> service.openDoor(buildRequest(), "Basic invalido", buildSigned(HASH)));

		assertEquals("401", ex.getCode());
	}

	@Test
	void openDoor_firmaInvalida_lanzaEmulatorException() throws EmulatorException {
		SignedRequest signed = buildSigned(HASH);
		doThrow(new EmulatorException("Firma de dispositivo invalida", "401")).when(deviceSignatureService)
				.verify(signed);

		EmulatorException ex = assertThrows(EmulatorException.class,
				() -> service.openDoor(buildRequest(), "Basic token", signed));

		assertEquals("401", ex.getCode());
		verify(doorRepository, never()).save(any(Door.class));
	}

	@Test
	void openDoor_firmanteDistintoAlImei_lanzaEmulatorException() throws EmulatorException {
		SignedRequest signed = buildSigned("b".repeat(64));

		EmulatorException ex = assertThrows(EmulatorException.class,
				() -> service.openDoor(buildRequest(), "Basic token", signed));

		assertEquals("401", ex.getCode());
		verify(doorRepository, never()).save(any(Door.class));
	}
}
