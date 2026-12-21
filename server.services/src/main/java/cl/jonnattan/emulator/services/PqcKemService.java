package cl.jonnattan.emulator.services;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Cipher;
import javax.crypto.KDF;
import javax.crypto.KEM;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.HKDFParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Servicio que centraliza la criptografia post-cuantica del registro de
 * dispositivos: Decaps ML-KEM-768 (FIPS 203), derivacion HKDF-SHA256 y cifrado
 * AES-256-GCM del secreto en reposo.
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0
 *
 */
@Service
public class PqcKemService {

	/** Largo de la llave publica ML-KEM-768 en formato RAW */
	public static final int RAW_PUBLIC_KEY_LEN = 1184;
	/** Largo del ciphertext ML-KEM-768 */
	public static final int CIPHERTEXT_LEN = 1088;
	/** Largo del secreto compartido y de las llaves derivadas */
	public static final int SECRET_LEN = 32;
	/** Largo del nonce de AES-GCM */
	public static final int GCM_NONCE_LEN = 12;
	/** Info HKDF de la llave local */
	public static final String INFO_LOCAL = "condo-local-v1";
	/** Info HKDF de la llave de firma de API */
	public static final String INFO_API = "condo-api-v1";

	private static final String KEM_ALG = "ML-KEM";
	private static final String KEM_PARAMS = "ML-KEM-768";
	private static final int GCM_TAG_BITS = 128;
	private static final String CODE_BAD_REQUEST = "400";
	private static final String CODE_INTERNAL = "500";
	/** Encabezado SubjectPublicKeyInfo fijo de ML-KEM-768 (22 bytes) */
	private static final byte[] SPKI_HEADER = HexFormat.of().parseHex("308204b2300b0609608648016503040402038204a100");

	private final SecureRandom random = new SecureRandom();
	private final PrivateKey serverPrivateKey;
	private final String keyId;
	private final byte[] atRestKey;

	/**
	 * Carga la configuracion criptografica y falla al arranque si es invalida.
	 *
	 * @param privateKeyB64 llave privada ML-KEM-768 en PKCS#8 Base64
	 * @param keyId         identificador de la llave del servidor
	 * @param atRestKeyB64  llave maestra AES-256 (32 bytes) en Base64
	 */
	public PqcKemService(@Value("${app.security.pqc.private-key}") String privateKeyB64,
			@Value("${app.security.pqc.key-id}") String keyId,
			@Value("${app.security.pqc.at-rest-key}") String atRestKeyB64) {
		if (keyId == null || keyId.isBlank() || keyId.length() > 32) {
			throw new IllegalStateException("app.security.pqc.key-id invalido (1 a 32 caracteres)");
		}
		this.keyId = keyId;
		this.serverPrivateKey = loadPrivateKey(privateKeyB64);
		this.atRestKey = Base64.getDecoder().decode(atRestKeyB64.trim());
		if (atRestKey.length != SECRET_LEN) {
			throw new IllegalStateException("app.security.pqc.at-rest-key debe ser de 32 bytes en Base64");
		}
	}

	private static PrivateKey loadPrivateKey(String privateKeyB64) {
		try {
			byte[] pkcs8 = Base64.getDecoder().decode(privateKeyB64.trim());
			return KeyFactory.getInstance(KEM_ALG).generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			throw new IllegalStateException("app.security.pqc.private-key invalida (se espera PKCS#8 ML-KEM-768 Base64)");
		}
	}

	/** Retorna el identificador de la llave publica vigente del servidor. */
	public String getKeyId() {
		return keyId;
	}

	/**
	 * Ejecuta Decaps con la llave del servidor.
	 *
	 * @param ciphertextB64 ciphertext RAW (1088 bytes) en Base64 estandar
	 * @param requestKeyId  key id informado por la app
	 * @return secreto compartido de 32 bytes
	 * @throws EmulatorException codigo 400 si los datos son invalidos
	 */
	public byte[] decapsulate(String ciphertextB64, String requestKeyId) throws EmulatorException {
		if (requestKeyId == null || !keyId.equals(requestKeyId)) {
			throw new EmulatorException("key_id desconocido", CODE_BAD_REQUEST);
		}
		byte[] ciphertext = decodeBase64(ciphertextB64, "kem_ct");
		if (ciphertext.length != CIPHERTEXT_LEN) {
			throw new EmulatorException("kem_ct con largo invalido", CODE_BAD_REQUEST);
		}
		try {
			KEM.Decapsulator decapsulator = KEM.getInstance(KEM_ALG).newDecapsulator(serverPrivateKey);
			byte[] secret = decapsulator.decapsulate(ciphertext).getEncoded();
			if (secret.length != SECRET_LEN) {
				throw new EmulatorException("Secreto KEM invalido", CODE_INTERNAL);
			}
			return secret;
		} catch (GeneralSecurityException e) {
			throw new EmulatorException("kem_ct invalido", CODE_BAD_REQUEST);
		}
	}

	private static byte[] decodeBase64(String value, String field) throws EmulatorException {
		if (value == null || value.isBlank()) {
			throw new EmulatorException(field + " es requerido", CODE_BAD_REQUEST);
		}
		try {
			return Base64.getDecoder().decode(value);
		} catch (IllegalArgumentException e) {
			throw new EmulatorException(field + " no es Base64 valido", CODE_BAD_REQUEST);
		}
	}

	/**
	 * HKDF-SHA256 (RFC 5869) con la API KDF del JDK.
	 *
	 * @param ikm  material de entrada
	 * @param salt sal
	 * @param info contexto
	 * @param len  largo de salida
	 * @return bytes derivados
	 */
	public byte[] hkdf(byte[] ikm, byte[] salt, byte[] info, int len) {
		try {
			KDF kdf = KDF.getInstance("HKDF-SHA256");
			return kdf.deriveData(HKDFParameterSpec.ofExtract().addIKM(ikm).addSalt(salt).thenExpand(info, len));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HKDF no disponible", e);
		}
	}

	/**
	 * Deriva la llave local (AES-256-GCM del lado de la app).
	 *
	 * @param deviceHashHex hash del dispositivo, 64 hex minuscula
	 * @param kemSecret     secreto KEM de 32 bytes
	 * @return 32 bytes
	 */
	public byte[] deriveLocalKey(String deviceHashHex, byte[] kemSecret) {
		return derive(deviceHashHex, kemSecret, INFO_LOCAL);
	}

	/**
	 * Deriva la llave de firma de peticiones (HMAC-SHA256).
	 *
	 * @param deviceHashHex hash del dispositivo, 64 hex minuscula
	 * @param kemSecret     secreto KEM de 32 bytes
	 * @return 32 bytes
	 */
	public byte[] deriveApiKey(String deviceHashHex, byte[] kemSecret) {
		return derive(deviceHashHex, kemSecret, INFO_API);
	}

	private byte[] derive(String deviceHashHex, byte[] kemSecret, String info) {
		byte[] ikm = HexFormat.of().parseHex(deviceHashHex);
		return hkdf(ikm, kemSecret, info.getBytes(StandardCharsets.US_ASCII), SECRET_LEN);
	}

	/**
	 * Cifra el secreto KEM para almacenarlo (AES-256-GCM, nonce aleatorio).
	 *
	 * @param secret secreto en claro
	 * @return Base64 de nonce||ciphertext||tag
	 */
	public String encryptAtRest(byte[] secret) {
		byte[] nonce = new byte[GCM_NONCE_LEN];
		random.nextBytes(nonce);
		return Base64.getEncoder().encodeToString(aesGcmEncrypt(atRestKey, nonce, secret));
	}

	/**
	 * Descifra el secreto almacenado.
	 *
	 * @param stored Base64 de nonce||ciphertext||tag
	 * @return secreto en claro
	 * @throws EmulatorException si el dato esta corrupto o la llave maestra cambio
	 */
	public byte[] decryptAtRest(String stored) throws EmulatorException {
		try {
			byte[] data = Base64.getDecoder().decode(stored);
			return aesGcmDecrypt(atRestKey, data);
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			throw new EmulatorException("No se pudo descifrar el secreto del dispositivo", "401");
		}
	}

	/**
	 * AES-256-GCM con nonce explicito.
	 *
	 * @param key       llave de 32 bytes
	 * @param nonce     nonce de 12 bytes
	 * @param plaintext datos en claro
	 * @return nonce||ciphertext||tag
	 */
	public byte[] aesGcmEncrypt(byte[] key, byte[] nonce, byte[] plaintext) {
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, nonce));
			byte[] body = cipher.doFinal(plaintext);
			byte[] out = new byte[nonce.length + body.length];
			System.arraycopy(nonce, 0, out, 0, nonce.length);
			System.arraycopy(body, 0, out, nonce.length, body.length);
			return out;
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Fallo AES-GCM", e);
		}
	}

	/**
	 * Descifra un dato en formato nonce||ciphertext||tag.
	 *
	 * @param key  llave de 32 bytes
	 * @param data dato almacenado
	 * @return texto en claro
	 * @throws GeneralSecurityException si el dato fue alterado o es muy corto
	 */
	public byte[] aesGcmDecrypt(byte[] key, byte[] data) throws GeneralSecurityException {
		if (data.length < GCM_NONCE_LEN + GCM_TAG_BITS / 8) {
			throw new GeneralSecurityException("Dato cifrado demasiado corto");
		}
		Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
		cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
				new GCMParameterSpec(GCM_TAG_BITS, data, 0, GCM_NONCE_LEN));
		return cipher.doFinal(data, GCM_NONCE_LEN, data.length - GCM_NONCE_LEN);
	}

	/**
	 * Genera un par de llaves ML-KEM-768.
	 *
	 * @return par de llaves
	 * @throws GeneralSecurityException si el JDK no soporta ML-KEM
	 */
	public static KeyPair generateKeyPair() throws GeneralSecurityException {
		return KeyPairGenerator.getInstance(KEM_PARAMS).generateKeyPair();
	}

	/**
	 * Convierte una llave publica (SPKI de Java) a RAW de 1184 bytes.
	 *
	 * @param publicKey llave publica ML-KEM-768
	 * @return llave RAW
	 */
	public static byte[] toRawPublicKey(PublicKey publicKey) {
		byte[] spki = publicKey.getEncoded();
		if (spki.length != SPKI_HEADER.length + RAW_PUBLIC_KEY_LEN
				|| !Arrays.equals(spki, 0, SPKI_HEADER.length, SPKI_HEADER, 0, SPKI_HEADER.length)) {
			throw new IllegalArgumentException("SPKI ML-KEM-768 inesperado");
		}
		return Arrays.copyOfRange(spki, SPKI_HEADER.length, spki.length);
	}

	/**
	 * Convierte una llave RAW de 1184 bytes a PublicKey de Java (antepone SPKI).
	 *
	 * @param raw llave RAW
	 * @return llave publica
	 * @throws GeneralSecurityException si la llave es invalida
	 */
	public static PublicKey toPublicKey(byte[] raw) throws GeneralSecurityException {
		if (raw.length != RAW_PUBLIC_KEY_LEN) {
			throw new GeneralSecurityException("Llave publica RAW con largo invalido");
		}
		byte[] spki = new byte[SPKI_HEADER.length + raw.length];
		System.arraycopy(SPKI_HEADER, 0, spki, 0, SPKI_HEADER.length);
		System.arraycopy(raw, 0, spki, SPKI_HEADER.length, raw.length);
		return KeyFactory.getInstance(KEM_ALG).generatePublic(new X509EncodedKeySpec(spki));
	}

	/**
	 * Encapsula contra una llave publica RAW (lado cliente; usado por tests y
	 * herramientas, no por el flujo del servidor).
	 *
	 * @param rawPublicKey llave RAW de 1184 bytes
	 * @return arreglo [ciphertext, secreto]
	 * @throws GeneralSecurityException si la llave es invalida
	 */
	public static byte[][] encapsulate(byte[] rawPublicKey) throws GeneralSecurityException {
		KEM.Encapsulated enc = KEM.getInstance(KEM_ALG).newEncapsulator(toPublicKey(rawPublicKey)).encapsulate();
		SecretKey secret = enc.key();
		return new byte[][] { enc.encapsulation(), secret.getEncoded() };
	}
}
