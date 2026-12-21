package cl.jonnattan.emulator.services;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cl.jonnattan.emulator.utils.EmulatorException;

class PqcKemServiceTest {

	private static final String KEY_ID = "test-key";
	private static final String HASH = "a".repeat(64);

	private KeyPair pair;
	private PqcKemService service;

	@BeforeEach
	void setUp() throws GeneralSecurityException {
		pair = PqcKemService.generateKeyPair();
		String priv = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
		String atRest = Base64.getEncoder().encodeToString(new byte[32]);
		service = new PqcKemService(priv, KEY_ID, atRest);
	}

	@Test
	void encapsDecaps_idaYVuelta_secretoCoincide() throws Exception {
		byte[] raw = PqcKemService.toRawPublicKey(pair.getPublic());
		byte[][] enc = PqcKemService.encapsulate(raw);

		byte[] secret = service.decapsulate(Base64.getEncoder().encodeToString(enc[0]), KEY_ID);

		assertEquals(1088, enc[0].length);
		assertEquals(32, secret.length);
		assertArrayEquals(enc[1], secret);
	}

	@Test
	void rawYSpki_conversionIdaYVuelta() throws Exception {
		byte[] raw = PqcKemService.toRawPublicKey(pair.getPublic());

		assertEquals(1184, raw.length);
		assertArrayEquals(pair.getPublic().getEncoded(), PqcKemService.toPublicKey(raw).getEncoded());
	}

	@Test
	void decapsulate_keyIdDistinto_lanza400() {
		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.decapsulate("AAAA", "otro"));

		assertEquals("400", ex.getCode());
	}

	@Test
	void decapsulate_largoInvalido_lanza400() {
		String shortCt = Base64.getEncoder().encodeToString(new byte[10]);

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.decapsulate(shortCt, KEY_ID));

		assertEquals("400", ex.getCode());
	}

	@Test
	void decapsulate_base64Invalido_lanza400() {
		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.decapsulate("%%%", KEY_ID));

		assertEquals("400", ex.getCode());
	}

	@Test
	void hkdf_vectorRfc5869Caso1() {
		byte[] ikm = new byte[22];
		Arrays.fill(ikm, (byte) 0x0b);
		HexFormat hex = HexFormat.of();

		byte[] okm = service.hkdf(ikm, hex.parseHex("000102030405060708090a0b0c"),
				hex.parseHex("f0f1f2f3f4f5f6f7f8f9"), 42);

		assertEquals("3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865",
				hex.formatHex(okm));
	}

	@Test
	void derive_localYApiSonDistintasYDeterministas() {
		byte[] secret = new byte[32];

		byte[] local = service.deriveLocalKey(HASH, secret);
		byte[] api = service.deriveApiKey(HASH, secret);

		assertNotEquals(HexFormat.of().formatHex(local), HexFormat.of().formatHex(api));
		assertArrayEquals(local, service.deriveLocalKey(HASH, secret));
	}

	@Test
	void atRest_cifraYDescifra() throws EmulatorException {
		byte[] secret = new byte[] { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23,
				24, 25, 26, 27, 28, 29, 30, 31, 32 };

		String stored = service.encryptAtRest(secret);

		assertNotEquals(stored, service.encryptAtRest(secret));
		assertArrayEquals(secret, service.decryptAtRest(stored));
	}

	@Test
	void atRest_datoAlterado_lanza401() {
		byte[] data = Base64.getDecoder().decode(service.encryptAtRest(new byte[32]));
		data[20] ^= 1;
		String tampered = Base64.getEncoder().encodeToString(data);

		EmulatorException ex = assertThrows(EmulatorException.class, () -> service.decryptAtRest(tampered));

		assertEquals("401", ex.getCode());
	}

	@Test
	void constructor_llavePrivadaInvalida_falla() {
		assertThrows(IllegalStateException.class, () -> new PqcKemService("AAAA", KEY_ID,
				Base64.getEncoder().encodeToString(new byte[32])));
	}
}
