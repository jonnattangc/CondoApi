package cl.jonnattan.emulator.services;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import cl.jonnattan.emulator.Card;
import cl.jonnattan.emulator.daos.IDaoCard;
import cl.jonnattan.emulator.interfaces.IEdrExternal;
import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Emulacion de los servicios externos que consume el backend EDR: EDG (tarjetas,
 * traspasos, comercios), notificaciones, MFA, SSO, buscador de comercios y softtoken.
 *
 * Todas las respuestas siguen el contrato que el backend deserializa y son siempre
 * exitosas, salvo los errores MFA para codigos incorrectos o desafios inexistentes.
 * Los correos no se envian: su contenido se imprime en consola.
 */
@Service
public class EdrExternalService implements IEdrExternal {

	private static final Logger logger = LoggerFactory.getLogger(EdrExternalService.class);

	/** Estado de exito que espera el backend en los meta de EDG */
	private static final String SUCCEEDED = "succeeded";
	/** Vigencia en segundos de los tokens OAuth emulados */
	private static final int EXPIRA_TOKEN_SEGUNDOS = 3600;
	/** Vigencia en minutos de un desafio MFA */
	private static final long MFA_VIGENCIA_MINUTOS = 10L;
	/** Saldo por defecto cuando la tarjeta no existe en el emulador */
	private static final double SALDO_DEFECTO = 1000000.0;
	/** Mensaje predeterminado ante un error no controlado del servicio */
	private static final String ERROR_SERVICIO = "Error ejecutando servicio EDR";

	private final IDaoCard cardRepository;
	private final ObjectMapper objectMapper;
	private final SecureRandom random = new SecureRandom();
	private final Map<String, DesafioMfa> desafiosMfa = new ConcurrentHashMap<>();

	public EdrExternalService(IDaoCard cardRepository, ObjectMapper objectMapper) {
		this.cardRepository = cardRepository;
		this.objectMapper = objectMapper;
	}

	@Override
	public Map<String, Object> generarAccessToken() throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> r = new LinkedHashMap<>();
			r.put("access_token", UUID.randomUUID().toString());
			r.put("expires_in", EXPIRA_TOKEN_SEGUNDOS);
			r.put("token_type", "Bearer");
			r.put("scope", "emulator");
			return r;
		});
	}

	@Override
	public Map<String, Object> detalleTarjeta(String numeroTarjeta) throws EmulatorException {
		return ejecutarServicio(() -> {
			Card card = buscarTarjeta(numeroTarjeta);
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("activatedInd", true);
			data.put("availableBalance", saldo(card));
			data.put("entityIdentificationValue", rut(card));
			data.put("borderoIdentification", 1L);
			data.put("cardNumber", numeroTarjeta);
			data.put("customerContractIdentification", 1L);
			data.put("hasObservation", false);
			data.put("isPersonalized", true);
			data.put("isReissue", false);
			data.put("lostCardInd", false);
			data.put("maskedCardNumber", enmascarar(numeroTarjeta));
			data.put("observationMessage", "");
			data.put("customerRiskConditionInd", false);
			data.put("tokenizedCardNumber", token(card, numeroTarjeta));
			return respuestaEdg(data, null);
		});
	}

	@Override
	public Map<String, Object> activarTarjeta(String numeroTarjeta) throws EmulatorException {
		return ejecutarServicio(() -> {
			logger.info("EDG activar tarjeta: {}", enmascarar(numeroTarjeta));
			return respuestaEdg(Boolean.TRUE, null);
		});
	}

	@Override
	public Map<String, Object> asignarPin(String numeroTarjeta, String pin, String rutBeneficiario) throws EmulatorException {
		return ejecutarServicio(() -> {
			logger.info("EDG asignar PIN a tarjeta: {} rut: {}", enmascarar(numeroTarjeta), rutBeneficiario);
			Card card = cardRepository.findByCardNumber(numeroTarjeta);
			if (card != null) {
				card.setPin(pin);
				cardRepository.save(card);
			}
			return respuestaEdg(Boolean.TRUE, null);
		});
	}

	@Override
	public Map<String, Object> operaciones(String numeroTarjeta) throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("operations", new ArrayList<Object>());
			return respuestaEdg(data, null);
		});
	}

	@Override
	public Map<String, Object> saldoTarjeta(String rutBeneficiario, String digitos) throws EmulatorException {
		return ejecutarServicio(() -> {
			return respuestaEdg(datosTarjetaEdg(rutBeneficiario, null, digitos), null);
		});
	}

	@Override
	public Map<String, Object> tarjetaPorCliente(String rutCliente, String rutBeneficiario) throws EmulatorException {
		return ejecutarServicio(() -> {
			return respuestaEdg(datosTarjetaEdg(rutBeneficiario, rutCliente, null), null);
		});
	}

	@Override
	public Map<String, Object> historialTraspasos(String rutBeneficiario, String digitos) throws EmulatorException {
		return ejecutarServicio(() -> {
			return respuestaEdg(new ArrayList<Object>(), null);
		});
	}

	@Override
	public Map<String, Object> limiteTraspaso(String rutCliente) throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("identifier", rutCliente);
			data.put("min_amount", 1.0);
			data.put("max_amount", 5000000.0);
			return respuestaEdg(data, null);
		});
	}

	@Override
	public Map<String, Object> ejecutarTraspaso(String cuerpo) throws EmulatorException {
		return ejecutarServicio(() -> {
			logger.info("EDG traspaso emulado: {}", cuerpo);
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("status", SUCCEEDED);
			return respuestaEdg(data, null);
		});
	}

	@Override
	public Map<String, Object> afiliadoPorCodigo(String codigo) throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> afiliado = new LinkedHashMap<>();
			afiliado.put("code", codigo);
			afiliado.put("name", "COMERCIO EMULADO " + codigo);
			afiliado.put("address", "DIRECCION EMULADA 123");
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("affiliates", List.of(afiliado));
			data.put("moreResults", false);
			return respuestaEdg(data, null);
		});
	}

	@Override
	public Map<String, Object> afiliadoPorNombre(String nombre) throws EmulatorException {
		return ejecutarServicio(() -> {
			List<Object> afiliados = new ArrayList<>();
			for (int i = 1; i <= 3; i++) {
				Map<String, Object> afiliado = new LinkedHashMap<>();
				afiliado.put("code", String.valueOf(1000 + i));
				afiliado.put("name", nombre + " " + i);
				afiliado.put("address", "DIRECCION EMULADA " + i);
				afiliados.add(afiliado);
			}
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("affiliates", afiliados);
			data.put("moreResults", false);
			return respuestaEdg(data, null);
		});
	}

	@Override
	public Map<String, Object> estadoPagosAfiliado(String codigo) throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> estado = new LinkedHashMap<>();
			estado.put("affiliate_payment_enable", true);
			Map<String, Object> data = new LinkedHashMap<>();
			data.put("payment_status", List.of(estado));
			return respuestaEdg(data, null);
		});
	}

	@Override
	public Map<String, Object> enviarCorreo(String cuerpo) throws EmulatorException {
		return ejecutarServicio(() -> {
			String contenido = cuerpo == null ? "" : cuerpo;
			logger.info("Correo no enviado (emulador). Contenido: {}", contenido);
			System.out.println("==================== CORREO EMULADO (NO ENVIADO) ====================");
			System.out.println(contenido);
			System.out.println("=====================================================================");
			Map<String, Object> r = new LinkedHashMap<>();
			r.put("success", true);
			r.put("data", "Correo emulado");
			r.put("errors", new ArrayList<Object>());
			return r;
		});
	}

	@Override
	public RespuestaExterna solicitarMfa(String cuerpo) throws EmulatorException {
		return ejecutarServicio(() -> {
			JsonNode nodo = leerJson(cuerpo);
			String rut = texto(nodo, "rut");
			String producto = texto(nodo, "product");
			String guid = UUID.randomUUID().toString();
			String otp = String.format("%06d", random.nextInt(1000000));
			Instant expira = Instant.now().plus(MFA_VIGENCIA_MINUTOS, ChronoUnit.MINUTES);
			desafiosMfa.put(guid, new DesafioMfa(rut, otp, expira));

			System.out.println("==================== CODIGO MFA EMULADO ====================");
			System.out.println("RUT: " + rut + " | Producto: " + producto + " | Codigo: " + otp);
			System.out.println("============================================================");
			logger.info("MFA emulado generado para rut {} producto {}", rut, producto);

			Map<String, Object> data = new LinkedHashMap<>();
			data.put("guid", guid);
			data.put("expiration", expira.toString());
			// EDG siempre incluye al menos un mensaje en la solicitud de OTP: el backend lee messages[0]
			Map<String, Object> mensaje = new LinkedHashMap<>();
			mensaje.put("level", "INFO");
			mensaje.put("text", "Código OTP enviado");
			mensaje.put("code", "OTP_SENT");
			Map<String, Object> meta = new LinkedHashMap<>();
			meta.put("status", SUCCEEDED);
			meta.put("messages", List.of(mensaje));
			Map<String, Object> r = new LinkedHashMap<>();
			r.put("data", data);
			r.put("meta", meta);
			return new RespuestaExterna(HttpStatus.OK, r);
		});
	}

	@Override
	public RespuestaExterna validarMfa(String cuerpo) throws EmulatorException {
		return ejecutarServicio(() -> {
			JsonNode nodo = leerJson(cuerpo);
			String rut = texto(nodo, "rut");
			String guid = texto(nodo, "guid");
			String codigo = texto(nodo, "code");
			DesafioMfa desafio = guid == null ? null : desafiosMfa.get(guid);

			if (desafio == null) {
				return errorMfa(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED", "El desafio MFA no existe o expiro");
			}
			if (desafio.expira().isBefore(Instant.now())) {
				desafiosMfa.remove(guid);
				return errorMfa(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED", "El codigo MFA expiro");
			}
			if (!desafio.rut().equalsIgnoreCase(rut) || !desafio.otp().equals(codigo)) {
				return errorMfa(HttpStatus.BAD_REQUEST, "INVALID_OTP", "Codigo MFA incorrecto");
			}
			desafiosMfa.remove(guid);
			Map<String, Object> meta = new LinkedHashMap<>();
			meta.put("status", SUCCEEDED);
			meta.put("messages", new ArrayList<Object>());
			Map<String, Object> r = new LinkedHashMap<>();
			r.put("meta", meta);
			return new RespuestaExterna(HttpStatus.OK, r);
		});
	}

	@Override
	public Map<String, Object> tokenBuscadorComercios() throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> r = new LinkedHashMap<>();
			r.put("exchangeToken", UUID.randomUUID().toString());
			r.put("expiresIn", (long) EXPIRA_TOKEN_SEGUNDOS);
			return r;
		});
	}

	@Override
	public Map<String, Object> validarOtpSofttoken() throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> result = new LinkedHashMap<>();
			result.put("validationDate", System.currentTimeMillis());
			result.put("remainingAttempts", 3);
			result.put("authorizationCode", String.format("%06d", random.nextInt(1000000)));
			result.put("ilcatId", "EMULATOR-ILCAT");
			result.put("ilcatLabel", "EMULATOR");
			Map<String, Object> r = new LinkedHashMap<>();
			r.put("responseCode", "OK");
			r.put("description", "OK");
			r.put("skipRenewKey", false);
			r.put("result", result);
			return r;
		});
	}

	@Override
	public Map<String, Object> borrarIlcatSofttoken() throws EmulatorException {
		return ejecutarServicio(() -> {
			Map<String, Object> r = new LinkedHashMap<>();
			r.put("responseCode", "OK");
			r.put("description", "OK");
			r.put("skipRenewKey", true);
			return r;
		});
	}

	/**
	 * Ejecuta una operacion y traduce cualquier falla a la excepcion del emulador.
	 *
	 * @param <T> tipo de respuesta
	 * @param operacion operacion del servicio
	 * @return resultado de la operacion
	 * @throws EmulatorException error con el mensaje predeterminado del servicio
	 */
	private <T> T ejecutarServicio(Supplier<T> operacion) throws EmulatorException {
		try {
			return operacion.get();
		} catch (Exception e) {
			logger.debug("Error ejecutando servicio EDR", e);
			throw new EmulatorException(ERROR_SERVICIO);
		}
	}

	/**
	 * Construye la respuesta EDG estandar con meta de exito.
	 *
	 * @param data contenido del campo data
	 * @param mensajes mensajes del meta; null se reemplaza por lista vacia
	 * @return mapa con data y meta
	 */
	private Map<String, Object> respuestaEdg(Object data, List<Object> mensajes) {
		Map<String, Object> meta = new LinkedHashMap<>();
		meta.put("status", SUCCEEDED);
		meta.put("messages", mensajes == null ? new ArrayList<Object>() : mensajes);
		Map<String, Object> r = new LinkedHashMap<>();
		r.put("data", data);
		r.put("meta", meta);
		return r;
	}

	/**
	 * Construye los datos de tarjeta usados por saldo y transferencias.
	 *
	 * @param rutBeneficiario RUT del beneficiario
	 * @param rutCliente RUT del cliente o null
	 * @param digitos ultimos digitos de la tarjeta o null
	 * @return mapa con los campos EdgCardInfo
	 */
	private Map<String, Object> datosTarjetaEdg(String rutBeneficiario, String rutCliente, String digitos) {
		Card card = digitos == null ? null : buscarPorDigitos(digitos);
		String numero = card != null ? card.getCardNumber() : "XXXXXXXXXXXX" + (digitos == null ? "0000" : digitos);
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("available_balance", saldo(card));
		data.put("beneficiary_rut", rutBeneficiario);
		data.put("client_rut", rutCliente == null ? rutBeneficiario : rutCliente);
		data.put("embossing_name", "BENEFICIARIO EMULADO");
		data.put("is_personalized", true);
		data.put("masked_card_number", enmascarar(numero));
		data.put("tokenized_card_number", token(card, numero));
		data.put("transfer_amount_enabled", true);
		return data;
	}

	/**
	 * Busca una tarjeta cuyo numero termina en los digitos indicados.
	 *
	 * @param digitos ultimos digitos
	 * @return primera tarjeta coincidente o null
	 */
	private Card buscarPorDigitos(String digitos) {
		for (Card c : cardRepository.findAll()) {
			if (c.getCardNumber() != null && c.getCardNumber().endsWith(digitos)) {
				return c;
			}
		}
		return null;
	}

	/**
	 * Busca una tarjeta por su numero completo.
	 *
	 * @param numero numero de tarjeta
	 * @return tarjeta encontrada o null
	 */
	private Card buscarTarjeta(String numero) {
		return numero == null ? null : cardRepository.findByCardNumber(numero);
	}

	/**
	 * Saldo disponible de la tarjeta o saldo por defecto.
	 *
	 * @param card tarjeta o null
	 * @return saldo en pesos
	 */
	private double saldo(Card card) {
		return card == null || card.getAmount() == null ? SALDO_DEFECTO : card.getAmount().doubleValue();
	}

	/**
	 * RUT del beneficiario de la tarjeta o un RUT emulado.
	 *
	 * @param card tarjeta o null
	 * @return RUT a informar
	 */
	private String rut(Card card) {
		return card == null || card.getRut() == null || "TBD".equals(card.getRut()) ? "11111111-1" : card.getRut();
	}

	/**
	 * Token de la tarjeta o un token derivado del numero.
	 *
	 * @param card tarjeta o null
	 * @param numero numero de tarjeta
	 * @return token a informar
	 */
	private String token(Card card, String numero) {
		return card != null && card.getToken() != null ? card.getToken() : UUID.nameUUIDFromBytes(String.valueOf(numero).getBytes()).toString();
	}

	/**
	 * Enmascara el numero de tarjeta dejando visibles los ultimos 4 digitos.
	 *
	 * @param numero numero de tarjeta
	 * @return numero enmascarado
	 */
	private String enmascarar(String numero) {
		if (numero == null || numero.length() <= 4) {
			return "************";
		}
		return "************" + numero.substring(numero.length() - 4);
	}

	/**
	 * Parsea un cuerpo JSON; ante un cuerpo vacio o invalido devuelve un nodo vacio.
	 *
	 * @param cuerpo texto JSON
	 * @return nodo JSON
	 */
	private JsonNode leerJson(String cuerpo) {
		try {
			return cuerpo == null || cuerpo.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(cuerpo);
		} catch (Exception e) {
			logger.warn("Cuerpo JSON invalido: {}", e.getMessage());
			return objectMapper.createObjectNode();
		}
	}

	/**
	 * Obtiene un campo de texto de un nodo JSON.
	 *
	 * @param nodo nodo JSON
	 * @param campo nombre del campo
	 * @return valor textual o null
	 */
	private String texto(JsonNode nodo, String campo) {
		JsonNode valor = nodo.get(campo);
		return valor == null || valor.isNull() ? null : valor.asText();
	}

	/**
	 * Construye una respuesta de error MFA con el formato que espera el backend.
	 *
	 * @param estado codigo HTTP
	 * @param codigo codigo MFA (INVALID_OTP, TOKEN_EXPIRED, ...)
	 * @param texto mensaje descriptivo
	 * @return respuesta con meta.status Failed
	 */
	private RespuestaExterna errorMfa(HttpStatus estado, String codigo, String texto) {
		Map<String, Object> mensaje = new LinkedHashMap<>();
		mensaje.put("level", "ERROR");
		mensaje.put("text", texto);
		mensaje.put("code", codigo);
		Map<String, Object> meta = new LinkedHashMap<>();
		meta.put("status", "Failed");
		meta.put("messages", List.of(mensaje));
		Map<String, Object> r = new LinkedHashMap<>();
		r.put("meta", meta);
		return new RespuestaExterna(estado, r);
	}

	/**
	 * Desafio MFA pendiente de validacion.
	 *
	 * @param rut RUT asociado al desafio
	 * @param otp codigo emitido
	 * @param expira instante de expiracion
	 */
	private record DesafioMfa(String rut, String otp, Instant expira) {
	}
}
