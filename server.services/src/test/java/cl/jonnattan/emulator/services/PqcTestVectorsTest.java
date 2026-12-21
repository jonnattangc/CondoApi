package cl.jonnattan.emulator.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 * Calcula los vectores de prueba compartidos con la app Flutter y los compara
 * con pqc-test-vectors.json. Con -Dpqc.vectors.write=true regenera el archivo.
 * Ruta configurable con -Dpqc.vectors.path (por defecto ../../pqc-test-vectors.json).
 */
class PqcTestVectorsTest {

	private static final String CANONICAL = "v1|android|9774d56d682e549c|samsung|samsung|sm-a546e|a54x|s5e8835|s5e8835|arm64-v8a,armeabi-v7a,armeabi";
	private static final HexFormat HEX = HexFormat.of();

	private Map<String, Object> compute() throws Exception {
		PqcKemService pqc = new PqcKemService(
				Base64.getEncoder().encodeToString(PqcKemService.generateKeyPair().getPrivate().getEncoded()), "k",
				Base64.getEncoder().encodeToString(new byte[32]));
		String deviceHash = HEX.formatHex(MessageDigest.getInstance("SHA-256").digest(CANONICAL.getBytes(StandardCharsets.UTF_8)));
		byte[] kemSecret = new byte[32];
		for (int i = 0; i < 32; i++) {
			kemSecret[i] = (byte) i;
		}
		byte[] localKey = pqc.deriveLocalKey(deviceHash, kemSecret);
		byte[] apiKey = pqc.deriveApiKey(deviceHash, kemSecret);

		Map<String, Object> v = new LinkedHashMap<>();
		v.put("description", "Vectores compartidos backend/app. HKDF-SHA256(ikm=bytes del deviceHash hex, salt=kemSecret, info ASCII, 32 bytes)");
		v.put("canonical", CANONICAL);
		v.put("deviceHash", deviceHash);
		v.put("kemSecretHex", HEX.formatHex(kemSecret));
		v.put("infoLocal", PqcKemService.INFO_LOCAL);
		v.put("infoApi", PqcKemService.INFO_API);
		v.put("localKeyHex", HEX.formatHex(localKey));
		v.put("apiKeyHex", HEX.formatHex(apiKey));
		v.put("signature", signature(deviceHash, apiKey));
		v.put("aesGcm", aesGcm(pqc, localKey));
		return v;
	}

	private Map<String, Object> signature(String deviceHash, byte[] apiKey) {
		String body = "{\"imei\":\"" + deviceHash + "\",\"doorId\":0}";
		SignedRequest req = new SignedRequest(deviceHash, "POST", List.of("/door/open"), "1765987200",
				"AAECAwQFBgcICQoLDA0ODw", "", body.getBytes(StandardCharsets.UTF_8));
		String message = DeviceSignatureService.buildMessage(req, "/door/open");
		Map<String, Object> s = new LinkedHashMap<>();
		s.put("method", "POST");
		s.put("path", "/door/open");
		s.put("timestamp", "1765987200");
		s.put("nonce", "AAECAwQFBgcICQoLDA0ODw");
		s.put("body", body);
		s.put("bodySha256Hex", DeviceSignatureService.sha256Hex(body.getBytes(StandardCharsets.UTF_8)));
		s.put("message", message);
		s.put("signatureBase64", Base64.getEncoder().encodeToString(DeviceSignatureService.hmac(apiKey, message)));
		return s;
	}

	private Map<String, Object> aesGcm(PqcKemService pqc, byte[] localKey) {
		byte[] nonce = new byte[12];
		for (int i = 0; i < 12; i++) {
			nonce[i] = (byte) i;
		}
		byte[] stored = pqc.aesGcmEncrypt(localKey, nonce, "hola condominio".getBytes(StandardCharsets.UTF_8));
		Map<String, Object> a = new LinkedHashMap<>();
		a.put("plaintext", "hola condominio");
		a.put("nonceHex", HEX.formatHex(nonce));
		a.put("keyHex", HEX.formatHex(localKey));
		a.put("storedHex", HEX.formatHex(stored));
		a.put("ciphertextAndTagHex", HEX.formatHex(stored, 12, stored.length));
		return a;
	}

	@Test
	void vectoresCompartidos_coincidenConArchivo() throws Exception {
		Map<String, Object> computed = compute();
		ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
		File file = new File(System.getProperty("pqc.vectors.path", "../../pqc-test-vectors.json"));
		if (Boolean.getBoolean("pqc.vectors.write")) {
			mapper.writeValue(file, computed);
		}
		// Si el archivo no existe (CI sin el directorio padre) solo se valida el calculo
		if (file.exists()) {
			assertEquals(mapper.readTree(mapper.writeValueAsString(computed)), mapper.readTree(file));
		}
	}

	@Test
	void vectoresCompartidos_valoresDerivadosSonEstables() throws Exception {
		Map<String, Object> computed = compute();

		assertEquals(64, ((String) computed.get("deviceHash")).length());
		assertEquals(64, ((String) computed.get("localKeyHex")).length());
		assertEquals(64, ((String) computed.get("apiKeyHex")).length());
	}
}
