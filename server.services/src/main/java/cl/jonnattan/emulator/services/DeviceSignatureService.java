package cl.jonnattan.emulator.services;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import cl.jonnattan.emulator.Neighbour;
import cl.jonnattan.emulator.daos.IDaoNeighbour;
import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Verifica la firma HMAC-SHA256 de las peticiones de la app movil: busca el
 * vecino por hash de dispositivo, deriva apiKey, valida ventana de tiempo y
 * rechaza nonces repetidos.
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0
 *
 */
@Service
public class DeviceSignatureService {

	private static final Logger logger = LoggerFactory.getLogger(DeviceSignatureService.class);

	/** Tolerancia maxima entre reloj del servidor y X-Timestamp (segundos) */
	public static final long MAX_SKEW_SECONDS = 300;
	private static final long NONCE_TTL_MILLIS = 5 * 60 * 1000L;
	private static final int NONCE_MAX_ENTRIES = 100_000;
	private static final Pattern HASH_PATTERN = Pattern.compile("^[0-9a-f]{64}$");
	private static final Pattern NONCE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{16,64}$");
	private static final Pattern TIMESTAMP_PATTERN = Pattern.compile("^[0-9]{1,12}$");
	private static final String CODE_UNAUTHORIZED = "401";

	private final IDaoNeighbour neighbourRepository;
	private final PqcKemService pqcKemService;
	private final Clock clock;
	private final NonceCache nonceCache;

	@Autowired
	public DeviceSignatureService(IDaoNeighbour neighbourRepository, PqcKemService pqcKemService) {
		this(neighbourRepository, pqcKemService, Clock.systemUTC());
	}

	/** Constructor con reloj inyectable (pruebas). */
	public DeviceSignatureService(IDaoNeighbour neighbourRepository, PqcKemService pqcKemService, Clock clock) {
		this.neighbourRepository = neighbourRepository;
		this.pqcKemService = pqcKemService;
		this.clock = clock;
		this.nonceCache = new NonceCache(NONCE_TTL_MILLIS, NONCE_MAX_ENTRIES, clock);
	}

	/**
	 * Verifica la firma de una peticion.
	 *
	 * @param request datos de la peticion firmada
	 * @throws EmulatorException codigo 401 ante cualquier falla
	 */
	public void verify(SignedRequest request) throws EmulatorException {
		validateFormat(request);
		long timestamp = Long.parseLong(request.timestamp());
		if (Math.abs(clock.millis() / 1000 - timestamp) > MAX_SKEW_SECONDS) {
			throw unauthorized("Timestamp fuera de ventana");
		}
		byte[] apiKey = loadApiKey(request.deviceHash());
		byte[] provided = decodeSignature(request.signature());
		if (!matchesAnyPath(request, apiKey, provided)) {
			throw unauthorized("Firma invalida");
		}
		if (!nonceCache.register(request.deviceHash() + ":" + request.nonce())) {
			throw unauthorized("Nonce repetido");
		}
	}

	private void validateFormat(SignedRequest request) throws EmulatorException {
		if (request.deviceHash() == null || !HASH_PATTERN.matcher(request.deviceHash()).matches()
				|| request.nonce() == null || !NONCE_PATTERN.matcher(request.nonce()).matches()
				|| request.timestamp() == null || !TIMESTAMP_PATTERN.matcher(request.timestamp()).matches()
				|| request.signature() == null || request.method() == null) {
			throw unauthorized("Cabeceras de firma ausentes o invalidas");
		}
	}

	private byte[] loadApiKey(String deviceHash) throws EmulatorException {
		Neighbour neighbour = neighbourRepository.findByImei(deviceHash);
		if (neighbour == null || neighbour.getKemSecret() == null) {
			throw unauthorized("Dispositivo no registrado");
		}
		byte[] kemSecret = pqcKemService.decryptAtRest(neighbour.getKemSecret());
		return pqcKemService.deriveApiKey(deviceHash, kemSecret);
	}

	private static byte[] decodeSignature(String signature) throws EmulatorException {
		try {
			return Base64.getDecoder().decode(signature);
		} catch (IllegalArgumentException e) {
			throw unauthorized("Firma no es Base64 valido");
		}
	}

	private boolean matchesAnyPath(SignedRequest request, byte[] apiKey, byte[] provided) throws EmulatorException {
		boolean valid = false;
		for (String path : request.candidatePaths()) {
			byte[] expected = hmac(apiKey, buildMessage(request, path));
			// No se corta el ciclo para no filtrar cual path coincidio
			valid |= MessageDigest.isEqual(expected, provided);
		}
		return valid;
	}

	/**
	 * Construye el mensaje firmado: METODO|PATH|TIMESTAMP|NONCE|SHA256HEX(body).
	 *
	 * @param request datos de la peticion
	 * @param path    path sin host ni query
	 * @return mensaje en texto
	 */
	public static String buildMessage(SignedRequest request, String path) {
		return request.method().toUpperCase(Locale.ROOT) + "|" + path + "|" + request.timestamp() + "|"
				+ request.nonce() + "|" + sha256Hex(request.body());
	}

	/**
	 * SHA-256 en hex minuscula; un body nulo equivale a vacio.
	 *
	 * @param body bytes
	 * @return hex de 64 caracteres
	 */
	public static String sha256Hex(byte[] body) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(body == null ? new byte[0] : body));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("SHA-256 no disponible", e);
		}
	}

	/**
	 * HMAC-SHA256.
	 *
	 * @param key     llave
	 * @param message mensaje
	 * @return 32 bytes
	 */
	public static byte[] hmac(byte[] key, String message) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(key, "HmacSHA256"));
			return mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HMAC no disponible", e);
		}
	}

	private static EmulatorException unauthorized(String reason) {
		logger.warn("Peticion firmada rechazada: {}", reason);
		return new EmulatorException("Firma de dispositivo invalida", CODE_UNAUTHORIZED);
	}
}
