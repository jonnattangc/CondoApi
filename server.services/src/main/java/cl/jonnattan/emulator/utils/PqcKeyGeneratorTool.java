package cl.jonnattan.emulator.utils;

import java.security.KeyPair;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import cl.jonnattan.emulator.services.PqcKemService;

/**
 * Utilidad de linea de comandos que genera un par de llaves ML-KEM-768 e imprime
 * los valores a configurar. No guarda nada en disco: copiar la salida a las
 * variables de entorno / gestor de secretos.
 *
 * Uso: java -cp server.services/target/classes cl.jonnattan.emulator.utils.PqcKeyGeneratorTool
 */
public final class PqcKeyGeneratorTool {

	private PqcKeyGeneratorTool() {
	}

	/**
	 * Punto de entrada.
	 *
	 * @param args sin uso
	 * @throws Exception si el JDK no soporta ML-KEM (requiere Java 25)
	 */
	public static void main(String[] args) throws Exception {
		KeyPair pair = PqcKemService.generateKeyPair();
		byte[] raw = PqcKemService.toRawPublicKey(pair.getPublic());
		byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw);
		byte[] atRest = new byte[32];
		new SecureRandom().nextBytes(atRest);
		System.out.println("PQC_PRIVATE_KEY (PKCS#8 Base64, SECRETO)=" + Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()));
		System.out.println("PQC_PUBLIC_KEY_RAW (Base64, " + raw.length + " bytes, publico)=" + Base64.getEncoder().encodeToString(raw));
		System.out.println("PQC_KEY_ID=" + HexFormat.of().formatHex(digest, 0, 8));
		System.out.println("PQC_AT_REST_KEY (SECRETO)=" + Base64.getEncoder().encodeToString(atRest));
	}
}
