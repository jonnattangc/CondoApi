package cl.jonnattan.emulator.services;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.jonnattan.emulator.Neighbour;
import cl.jonnattan.emulator.daos.IDaoNeighbour;
import cl.jonnattan.emulator.utils.EmulatorException;

@ExtendWith(MockitoExtension.class)
class DeviceSignatureServiceTest {

	private static final long NOW = 1765987200L;
	private static final String HASH = "a".repeat(64);
	private static final String NONCE = "AAECAwQFBgcICQoLDA0ODw";
	private static final byte[] BODY = "{\"imei\":\"x\",\"doorId\":0}".getBytes(StandardCharsets.UTF_8);

	@Mock
	private IDaoNeighbour neighbourRepository;

	private PqcKemService pqc;
	private DeviceSignatureService service;
	private byte[] apiKey;

	@BeforeEach
	void setUp() throws GeneralSecurityException {
		String priv = Base64.getEncoder().encodeToString(PqcKemService.generateKeyPair().getPrivate().getEncoded());
		pqc = new PqcKemService(priv, "k", Base64.getEncoder().encodeToString(new byte[32]));
		byte[] kemSecret = new byte[32];
		Neighbour neighbour = new Neighbour();
		neighbour.setImei(HASH);
		neighbour.setKemSecret(pqc.encryptAtRest(kemSecret));
		lenient().when(neighbourRepository.findByImei(HASH)).thenReturn(neighbour);
		apiKey = pqc.deriveApiKey(HASH, kemSecret);
		Clock clock = Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC);
		service = new DeviceSignatureService(neighbourRepository, pqc, clock);
	}

	private SignedRequest signed(String timestamp, String nonce, byte[] body, String path) {
		SignedRequest unsigned = new SignedRequest(HASH, "post", List.of(path), timestamp, nonce, "", body);
		String message = DeviceSignatureService.buildMessage(unsigned, path);
		String sig = Base64.getEncoder().encodeToString(DeviceSignatureService.hmac(apiKey, message));
		return new SignedRequest(HASH, "post", List.of("/other", path), timestamp, nonce, sig, body);
	}

	@Test
	void verify_firmaValida_noLanza() {
		SignedRequest request = signed(String.valueOf(NOW), NONCE, BODY, "/door/open");

		assertDoesNotThrow(() -> service.verify(request));
	}

	@Test
	void verify_bodyAlterado_lanza401() {
		SignedRequest ok = signed(String.valueOf(NOW), NONCE, BODY, "/door/open");
		SignedRequest tampered = new SignedRequest(HASH, ok.method(), ok.candidatePaths(), ok.timestamp(), ok.nonce(),
				ok.signature(), "{\"doorId\":9}".getBytes(StandardCharsets.UTF_8));

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.verify(tampered));

		assertEquals("401", ex.getCode());
	}

	@Test
	void verify_timestampViejo_lanza401() {
		SignedRequest request = signed(String.valueOf(NOW - 301), NONCE, BODY, "/door/open");

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.verify(request));

		assertEquals("401", ex.getCode());
	}

	@Test
	void verify_timestampEnElLimite_esValido() {
		SignedRequest request = signed(String.valueOf(NOW - 300), NONCE, BODY, "/door/open");

		assertDoesNotThrow(() -> service.verify(request));
	}

	@Test
	void verify_nonceRepetido_lanza401() throws EmulatorException {
		SignedRequest request = signed(String.valueOf(NOW), NONCE, BODY, "/door/open");
		service.verify(request);

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.verify(request));

		assertEquals("401", ex.getCode());
	}

	@Test
	void verify_firmaFallidaNoConsumeNonce() throws EmulatorException {
		SignedRequest ok = signed(String.valueOf(NOW), NONCE, BODY, "/door/open");
		SignedRequest bad = new SignedRequest(HASH, ok.method(), ok.candidatePaths(), ok.timestamp(), ok.nonce(),
				Base64.getEncoder().encodeToString(new byte[32]), ok.body());
		assertThrows(EmulatorException.class, () -> service.verify(bad));

		assertDoesNotThrow(() -> service.verify(ok));
	}

	@Test
	void verify_dispositivoNoRegistrado_lanza401() {
		String other = "b".repeat(64);
		when(neighbourRepository.findByImei(other)).thenReturn(null);
		SignedRequest request = new SignedRequest(other, "POST", List.of("/door/open"), String.valueOf(NOW), NONCE,
				"AAAA", BODY);

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.verify(request));

		assertEquals("401", ex.getCode());
	}

	@Test
	void verify_cabecerasAusentes_lanza401() {
		SignedRequest request = new SignedRequest(null, "POST", List.of("/door/open"), null, null, null, BODY);

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.verify(request));

		assertEquals("401", ex.getCode());
	}

	@Test
	void sha256Hex_bodyVacio_esHashDeCadenaVacia() {
		assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
				DeviceSignatureService.sha256Hex(new byte[0]));
	}
}
