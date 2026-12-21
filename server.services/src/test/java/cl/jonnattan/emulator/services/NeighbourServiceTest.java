package cl.jonnattan.emulator.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.jonnattan.emulator.Neighbour;
import cl.jonnattan.emulator.daos.IDaoNeighbour;
import cl.jonnattan.emulator.dto.neighbour.NeighbourRequestDTO;
import cl.jonnattan.emulator.dto.neighbour.ValidateImeiResponseDTO;
import cl.jonnattan.emulator.utils.EmulatorException;

@ExtendWith(MockitoExtension.class)
class NeighbourServiceTest {

	@Mock
	private IDaoNeighbour neighbourRepository;

	@Mock
	private MobileAuthService mobileAuthService;

	@Mock
	private PqcKemService pqcKemService;

	@InjectMocks
	private NeighbourService service;

	@Test
	void validateImei_imeiExistente_retornaDatosDelVecino() throws EmulatorException {
		Neighbour neighbour = new Neighbour();
		neighbour.setName("Juan Perez");
		neighbour.setDepto("101");
		neighbour.setTorre("A");
		when(neighbourRepository.findByImei("123456")).thenReturn(neighbour);

		ValidateImeiResponseDTO result = service.validateImei("123456", "Basic token");

		assertEquals("Juan Perez", result.getNombre());
		assertEquals("101", result.getDepto());
		assertEquals("A", result.getTorre());
	}

	@Test
	void validateImei_imeiNoExiste_lanzaEmulatorException() throws EmulatorException {
		when(neighbourRepository.findByImei("999")).thenReturn(null);

		EmulatorException ex = assertThrows(EmulatorException.class,
				() -> service.validateImei("999", "Basic token"));

		assertEquals("404", ex.getCode());
	}

	@Test
	void validateImei_authInvalida_lanzaEmulatorException() throws EmulatorException {
		doThrow(new EmulatorException("Token de autorización inválido", "401")).when(mobileAuthService)
				.validate("Basic invalido");

		EmulatorException ex = assertThrows(EmulatorException.class,
				() -> service.validateImei("123456", "Basic invalido"));

		assertEquals("401", ex.getCode());
	}

	private static final String HASH = "a".repeat(64);

	private NeighbourRequestDTO buildSaveRequest() {
		NeighbourRequestDTO request = new NeighbourRequestDTO();
		request.setImei(HASH);
		request.setName("Juan Perez");
		request.setMail("juan@test.cl");
		request.setDepto("101");
		request.setTorre("A");
		request.setPet(Boolean.TRUE);
		request.setKemCt("Y3Q=");
		request.setKeyId("key1");
		return request;
	}

	@Test
	void saveNeighbour_datosValidos_persisteSecretoCifradoYRetornaTrue() throws EmulatorException {
		byte[] secret = new byte[32];
		when(pqcKemService.decapsulate("Y3Q=", "key1")).thenReturn(secret);
		when(pqcKemService.encryptAtRest(secret)).thenReturn("cifrado");
		when(neighbourRepository.findByImei(HASH)).thenReturn(null);

		Boolean result = service.saveNeighbour(buildSaveRequest());

		assertEquals(Boolean.TRUE, result);
		ArgumentCaptor<Neighbour> captor = ArgumentCaptor.forClass(Neighbour.class);
		verify(neighbourRepository).save(captor.capture());
		assertEquals("cifrado", captor.getValue().getKemSecret());
		assertEquals("key1", captor.getValue().getKemKeyId());
		assertEquals(HASH, captor.getValue().getImei());
	}

	@Test
	void saveNeighbour_vecinoExistente_reemplazaLaClave() throws EmulatorException {
		Neighbour existing = new Neighbour();
		existing.setImei(HASH);
		existing.setKemSecret("viejo");
		byte[] secret = new byte[32];
		when(pqcKemService.decapsulate("Y3Q=", "key1")).thenReturn(secret);
		when(pqcKemService.encryptAtRest(secret)).thenReturn("nuevo");
		when(neighbourRepository.findByImei(HASH)).thenReturn(existing);

		service.saveNeighbour(buildSaveRequest());

		assertEquals("nuevo", existing.getKemSecret());
		verify(neighbourRepository).save(existing);
	}

	@Test
	void saveNeighbour_kemInvalido_lanza400SinPersistir() throws EmulatorException {
		when(pqcKemService.decapsulate("Y3Q=", "key1")).thenThrow(new EmulatorException("kem_ct invalido", "400"));

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.saveNeighbour(buildSaveRequest()));

		assertEquals("400", ex.getCode());
		verify(neighbourRepository, never()).save(any(Neighbour.class));
	}

	@Test
	void saveNeighbour_imeiNoEsHash_lanza400() {
		NeighbourRequestDTO request = buildSaveRequest();
		request.setImei("123456789012345");

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.saveNeighbour(request));

		assertEquals("400", ex.getCode());
		verify(neighbourRepository, never()).save(any(Neighbour.class));
	}
}
