package cl.jonnattan.emulator.controllers;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.jonnattan.emulator.dto.CommerceMailResponseDTO;
import cl.jonnattan.emulator.dto.CommerceTokenResponseDTO;
import cl.jonnattan.emulator.dto.EdrPayAuthorizeRequestDTO;
import cl.jonnattan.emulator.dto.EdrPaymentAuthorizeResponseDTO;
import cl.jonnattan.emulator.dto.EdrPaymentCreateCryptogramRequestDTO;
import cl.jonnattan.emulator.dto.EdrPaymentLogonRequestDTO;
import cl.jonnattan.emulator.dto.EdrPaymentReverseRequestDTO;
import cl.jonnattan.emulator.dto.EdrTokenEnrollmentRequestDTO;
import cl.jonnattan.emulator.dto.EdrTokenGetDigitalPanRequestDTO;
import cl.jonnattan.emulator.dto.EdrTokenLogonRequestDTO;
import cl.jonnattan.emulator.dto.ErrorData;
import cl.jonnattan.emulator.interfaces.ICard;
import cl.jonnattan.emulator.interfaces.IConfigurations;
import cl.jonnattan.emulator.interfaces.IEdr;
import cl.jonnattan.emulator.interfaces.IEdrExternal;
import cl.jonnattan.emulator.interfaces.IPrm;
import cl.jonnattan.emulator.interfaces.ITransactions;
import cl.jonnattan.emulator.interfaces.ITrm;
import cl.jonnattan.emulator.utils.ConfException;
import cl.jonnattan.emulator.utils.EmulatorException;
import cl.jonnattan.emulator.utils.UtilConst;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Controlador unico del emulador EDR.
 *
 * Expone bajo el contexto {@code /edr} todos los servicios externos que consume el
 * backend. Cada ruta conserva el path real de su servicio, de modo que basta con
 * cambiar el esquema y host de la baseurl por {@code http://servidor:8050/emulator/edr}
 * (y, para softtoken, apuntar a {@code /edr/soft-token-mapi}).
 */
@RestController
@RequestMapping("/edr")
@Tag(name = "EDR - Servicios emulados", description = "Emulador unico de todos los servicios externos consumidos por el backend EDR: TecApi, EDG, notificaciones, MFA, SSO, buscador de comercios y softtoken")
public class EdrController {

	private static final Logger logger = LoggerFactory.getLogger(EdrController.class);

	/** Identificador de cliente usado en los headers emulados cuando la solicitud no lo informa */
	private static final String SIN_DATO = "NO_INFO";

	private final IEdr edrService;
	private final IConfigurations configService;
	private final ICard cardService;
	private final ITransactions transactionService;
	private final ITrm trmService;
	private final IPrm prmService;
	private final IEdrExternal edrExternal;
	private final ObjectMapper objectMapper;

	public EdrController(IEdr edrService, IConfigurations configService, ICard cardService,
			ITransactions transactionService, ITrm trmService, IPrm prmService, IEdrExternal edrExternal,
			ObjectMapper objectMapper) {
		this.edrService = edrService;
		this.configService = configService;
		this.cardService = cardService;
		this.transactionService = transactionService;
		this.trmService = trmService;
		this.prmService = prmService;
		this.edrExternal = edrExternal;
		this.objectMapper = objectMapper;
	}

	/** Accion que produce el cuerpo de una respuesta y puede completar sus headers */
	@FunctionalInterface
	private interface Accion {
		Object ejecutar(HttpHeaders headersTx) throws EmulatorException, ConfException;
	}

	// ------------------------------------------------------------------
	// Login EDR / JUNAEB (tickets SWT)
	// ------------------------------------------------------------------

	@Operation(summary = "Probar login EDR", description = "Endpoint de prueba para formularios de autenticacion sin navegador.")
	@PostMapping(path = "/login/tickettest", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE }, produces = { MediaType.APPLICATION_FORM_URLENCODED_VALUE })
	public ResponseEntity<Object> handleNonBrowserSubmissions(@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/login/tickettest****************************");
		return new ResponseEntity<>("Thank you for submitting feedback", HttpStatus.OK);
	}

	@Operation(summary = "Autenticar EDR", description = "Emula el login de TRT y retorna el ticket correspondiente.")
	@PostMapping(value = "/login/ticket", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE })
	public ResponseEntity<Object> loginTicket(@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/login/ticket****************************");
		return ejecutar("/login/ticket", HttpStatus.OK, h -> edrService.loginEdr(headersRx));
	}

	@Operation(summary = "Autenticar JUNAEB", description = "Emula el login de TRJ y retorna el ticket correspondiente.")
	@PostMapping(value = "/login/beanuj", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE }, produces = { MediaType.APPLICATION_FORM_URLENCODED_VALUE })
	public ResponseEntity<Object> loginJunaeb(@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/login/beanuj****************************");
		return ejecutar("/login/beanuj", HttpStatus.OK, h -> edrService.loginEdr(headersRx));
	}

	@Operation(summary = "Login SWT TRT", description = "Path real del login SWT de TRT. Credenciales en el cuerpo (form) o en headers.")
	@PostMapping(path = { "/sitefinity/Authenticate/SWT", "/Sitefinity/Authenticate/SWT" })
	public ResponseEntity<Object> loginSwt(@RequestBody(required = false) String cuerpo,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/Authenticate/SWT****************************");
		return ejecutar("/sitefinity/Authenticate/SWT", HttpStatus.OK,
				h -> edrService.loginEdr(parametrosLogin(cuerpo, headersRx)));
	}

	// ------------------------------------------------------------------
	// SSO / OAuth (access token para EDG, traspasos, comercios, MFA y notificaciones)
	// ------------------------------------------------------------------

	@Operation(summary = "Token OAuth", description = "Emula el endpoint connect/token (client_credentials) de IS4 y SSO.")
	@PostMapping(value = "/connect/token")
	public ResponseEntity<Object> connectToken(@RequestBody(required = false) String cuerpo) {
		logger.info("****************************/connect/token****************************");
		return new ResponseEntity<>(edrExternal.generarAccessToken(), HttpStatus.OK);
	}

	// ------------------------------------------------------------------
	// TecApi - pagos (ptm) y tokenizacion (ttm / trm / prm)
	// ------------------------------------------------------------------

	@Operation(summary = "Autorizar pago", description = "Autoriza una transaccion y devuelve el id de autorizacion.")
	@PostMapping(value = "/pay/ptm/v1/authorizations")
	public ResponseEntity<Object> authorizations(@Valid @RequestBody EdrPayAuthorizeRequestDTO transaction,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/pay/ptm/v1/authorizations****************************");
		return ejecutar("/pay/ptm/v1/authorizations", HttpStatus.OK, headersTx -> {
			EdrPaymentAuthorizeResponseDTO r = transactionService.createTransaction(transaction, headersRx);
			headersTx.add("location", "EMULATOR/APITEC/authorizations/" + r.getTransactionex().getAuthnumber());
			return r;
		});
	}

	@Operation(summary = "Estado de autorizacion", description = "Consulta el estado de una autorizacion (path con id).")
	@GetMapping(value = "/pay/ptm/v1/authorizations/status/**")
	public ResponseEntity<Object> authorizationStatus(HttpServletRequest request) {
		logger.info("****************************/pay/ptm/v1/authorizations/status****************************");
		String id = idDesdeRuta(request, "/status/");
		Map<String, Object> cuerpo = new java.util.LinkedHashMap<>();
		cuerpo.put("requestorInfo", Map.of("rid", SIN_DATO));
		cuerpo.put("transaction", Map.of("authorization", Map.of("id", id), "amount", "0", "nsu", "0", "rrn", "0",
				"country", "CL", "currency", "CLP"));
		cuerpo.put("transactionex", Map.of("status", UtilConst.STATUS_APPROVED, "authnumber", id,
				"responsecode", UtilConst.RESPONSE_CODE_200, "availablebalance", UtilConst.DEFAULT_BALANCE));
		return new ResponseEntity<>(cuerpo, HttpStatus.OK);
	}

	@Operation(summary = "Reversar pago", description = "Anula una transaccion autorizada y restaura el saldo.")
	@PostMapping(value = "/pay/ptm/v1/voids")
	public ResponseEntity<Object> reverse(@Valid @RequestBody EdrPaymentReverseRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/pay/ptm/v1/voids****************************");
		return ejecutar("/pay/ptm/v1/voids", HttpStatus.OK, headersTx -> {
			headersTx.add(UtilConst.REQUEST_ID, requestId(headersRx));
			return transactionService.reverseTransaction(request, headersRx);
		});
	}

	@Operation(summary = "Estado de reversa", description = "Consulta el estado de una reversa (path con id).")
	@GetMapping(value = "/pay/ptm/v1/voids/status/**")
	public ResponseEntity<Object> reverseStatus(HttpServletRequest request) {
		logger.info("****************************/pay/ptm/v1/voids/status****************************");
		String id = idDesdeRuta(request, "/status/");
		Map<String, Object> cuerpo = new java.util.LinkedHashMap<>();
		cuerpo.put("requestorInfo", Map.of("rid", SIN_DATO));
		cuerpo.put("transactionVoid", Map.of("authorization", Map.of("id", id)));
		cuerpo.put("transactionex", Map.of("status", UtilConst.STATUS_APPROVED, "mcc", UtilConst.EMULATOR_MCC,
				"authnumber", id, "responsecode", UtilConst.RESPONSE_CODE_200, "availablebalance", UtilConst.DEFAULT_BALANCE));
		return new ResponseEntity<>(cuerpo, HttpStatus.OK);
	}

	@Operation(summary = "Enrolar dispositivo", description = "Enrola una tarjeta; responde 201 como exige el backend.")
	@PostMapping(value = "/tsp/ttm/v1/enrollments")
	public ResponseEntity<Object> deviceEnroll(@Valid @RequestBody EdrTokenEnrollmentRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/enrollments****************************");
		return ejecutar("/tsp/ttm/v1/enrollments", HttpStatus.CREATED, h -> cardService.enrollDevice(request, headersRx));
	}

	@Operation(summary = "Buscar tarjeta digital (PAR)", description = "Obtiene la referencia de la tarjeta asociada a una busqueda PAR.")
	@PostMapping(value = "/tsp/ttm/v1/par/search")
	public ResponseEntity<Object> deviceSearch(@Valid @RequestBody EdrTokenGetDigitalPanRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/par/search****************************");
		return ejecutar("/tsp/ttm/v1/par/search", HttpStatus.OK, h -> cardService.cardSearch(request, headersRx));
	}

	@Operation(summary = "Consultar token", description = "Obtiene el estado y los datos de un token.")
	@GetMapping(value = "/tsp/ttm/v1/tokens/{token}")
	public ResponseEntity<Object> getToken(@Parameter(description = "Identificador del token", required = true) @PathVariable("token") String token,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/tokens/{token}****************************");
		return ejecutar("/tsp/ttm/v1/tokens/{token}", HttpStatus.OK, h -> cardService.getToken(token, headersRx));
	}

	@Operation(summary = "Confirmar adquisicion de token", description = "Notifica que el token fue adquirido.")
	@PostMapping(value = "/tsp/ttm/v1/tokens/{token}/acquired")
	public ResponseEntity<Object> getAcquire(@PathVariable("token") String token, @Parameter(hidden = true) @RequestHeader HttpHeaders headerRx) {
		logger.info("token adquirido: {}", token);
		return new ResponseEntity<>("OK", HttpStatus.OK);
	}

	@Operation(summary = "Eliminar token", description = "Elimina un token del requestor y devuelve el motivo.")
	@PostMapping(value = "/tsp/ttm/v1/tokens/{token}/delete")
	public ResponseEntity<Object> deleteToken(@PathVariable("token") String token, @RequestBody(required = false) Map<String, Object> cuerpo) {
		logger.info("eliminar token: {}", token);
		String rid = SIN_DATO;
		if (cuerpo != null && cuerpo.get("requestorinfo") instanceof Map<?, ?> info && info.get("rid") != null) {
			rid = String.valueOf(info.get("rid"));
		}
		Map<String, Object> respuesta = new java.util.LinkedHashMap<>();
		respuesta.put("requestorinfo", Map.of("rid", rid));
		respuesta.put("reason", "Reset Account");
		return new ResponseEntity<>(respuesta, HttpStatus.OK);
	}

	@Operation(summary = "Generar criptograma", description = "Genera un criptograma para autorizar operaciones con el token.")
	@PostMapping(value = "/tsp/ttm/v1/tokens/{token}/cryptograms")
	public ResponseEntity<Object> cryptograms(@PathVariable("token") String token, @RequestBody EdrPaymentCreateCryptogramRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/tokens/{token}/cryptograms****************************");
		return ejecutar("/tsp/ttm/v1/tokens/{token}/cryptograms", HttpStatus.OK,
				h -> transactionService.createCriptogram(request, headersRx, token));
	}

	@Operation(summary = "Logon PRM", description = "Autentica un requestor de pagos y entrega access_token en header.")
	@PostMapping(value = "/pay/prm/v1/requestors/{requestor}/logon")
	public ResponseEntity<Object> logonPrm(@PathVariable("requestor") String requestor, @RequestBody EdrPaymentLogonRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders header) {
		logger.info("****************************/pay/prm/v1/requestors/{requestor}/logon****************************");
		return ejecutar("/pay/prm/v1/requestors/{requestor}/logon", HttpStatus.OK, headersTx -> {
			Object cuerpo = prmService.logon(requestor, header, request);
			headersTx.add(UtilConst.ACCESS_TOKEN, tokenEmulado("EMULATOR-PAYMENT"));
			return cuerpo;
		});
	}

	@Operation(summary = "Logon TRM", description = "Autentica un requestor de tokens y entrega access_token en header.")
	@PostMapping(value = "/tsp/trm/v1/requestors/{requestor}/logon")
	public ResponseEntity<Object> logonTrm(@PathVariable("requestor") String requestor, @RequestBody EdrTokenLogonRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/trm/v1/requestors/{requestor}/logon****************************");
		return ejecutar("/tsp/trm/v1/requestors/{requestor}/logon", HttpStatus.OK, headersTx -> {
			Object cuerpo = trmService.logon(requestor, headersRx, request);
			headersTx.add(UtilConst.ACCESS_TOKEN, tokenEmulado("EMULATOR-TOKEN"));
			return cuerpo;
		});
	}

	// ------------------------------------------------------------------
	// EDG - tarjetas de alimentacion (foods)
	// ------------------------------------------------------------------

	@Operation(summary = "Procesar tarjeta de alimentacion", description = "Consulta una tarjeta o ejecuta una accion sobre ella segun la subruta.")
	@RequestMapping(value = "/api/v1/foods/cards/**")
	public ResponseEntity<Object> edgCardSearch(@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headerRx) {
		logger.info("****************************/api/v1/foods/cards******************************");
		return ejecutar("/api/v1/foods/cards", HttpStatus.OK, h -> cardService.processTNP(request, headerRx));
	}

	// ------------------------------------------------------------------
	// EDG - tarjetas (card-api v2)
	// ------------------------------------------------------------------

	@Operation(summary = "Detalle de tarjeta EDG", description = "Detalle de una tarjeta de alimentacion.")
	@PostMapping(value = "/card-api/api/v2/cards/cardDetail")
	public ResponseEntity<Object> cardDetail(@RequestBody(required = false) Map<String, Object> cuerpo) {
		return new ResponseEntity<>(edrExternal.detalleTarjeta(texto(cuerpo, "cardNumber")), HttpStatus.OK);
	}

	@Operation(summary = "Activar tarjeta EDG", description = "Activa una tarjeta de alimentacion.")
	@PostMapping(value = "/card-api/api/v2/cards/activate-card")
	public ResponseEntity<Object> activateCard(@RequestBody(required = false) Map<String, Object> cuerpo) {
		return new ResponseEntity<>(edrExternal.activarTarjeta(texto(cuerpo, "cardNumber")), HttpStatus.OK);
	}

	@Operation(summary = "Asignar PIN EDG", description = "Asigna el PIN de una tarjeta de alimentacion.")
	@PostMapping(value = "/card-api/api/v2/cards/assign-pin")
	public ResponseEntity<Object> assignPin(@RequestBody(required = false) Map<String, Object> cuerpo) {
		return new ResponseEntity<>(edrExternal.asignarPin(texto(cuerpo, "cardNumber"), texto(cuerpo, "pin"),
				texto(cuerpo, "beneficiary_rut")), HttpStatus.OK);
	}

	@Operation(summary = "Operaciones de tarjeta EDG", description = "Operaciones registradas de una tarjeta.")
	@PostMapping(value = "/card-api/api/v2/cards/operations")
	public ResponseEntity<Object> operations(@RequestBody(required = false) Map<String, Object> cuerpo) {
		return new ResponseEntity<>(edrExternal.operaciones(texto(cuerpo, "cardNumber")), HttpStatus.OK);
	}

	// ------------------------------------------------------------------
	// EDG - saldo, traspasos y comercios (api v1 / card-balance v2)
	// ------------------------------------------------------------------

	@Operation(summary = "Saldo por RUT y digitos", description = "Datos y saldo de una tarjeta por RUT de beneficiario y ultimos digitos.")
	@GetMapping(value = "/card-balance/api/v2/beneficiary/{rut}/card/{digits}")
	public ResponseEntity<Object> saldoTarjeta(@PathVariable("rut") String rut, @PathVariable("digits") String digits) {
		return new ResponseEntity<>(edrExternal.saldoTarjeta(rut, digits), HttpStatus.OK);
	}

	@Operation(summary = "Tarjeta por cliente y beneficiario", description = "Informacion de tarjeta para traspasos.")
	@GetMapping(value = "/api/v1/clients/{client}/beneficiaries/{beneficiary}")
	public ResponseEntity<Object> tarjetaPorCliente(@PathVariable("client") String client, @PathVariable("beneficiary") String beneficiary) {
		return new ResponseEntity<>(edrExternal.tarjetaPorCliente(client, beneficiary), HttpStatus.OK);
	}

	@Operation(summary = "Historial de traspasos", description = "Historial de traspasos de una tarjeta.")
	@GetMapping(value = "/api/v1/foods/beneficiaries/{beneficiary}/cards/{digits}/actions/transfers")
	public ResponseEntity<Object> historialTraspasos(@PathVariable("beneficiary") String beneficiary, @PathVariable("digits") String digits) {
		return new ResponseEntity<>(edrExternal.historialTraspasos(beneficiary, digits), HttpStatus.OK);
	}

	@Operation(summary = "Limite de traspaso por cliente", description = "Monto minimo y maximo de traspaso del cliente.")
	@GetMapping(value = "/api/v1/clients/{client}")
	public ResponseEntity<Object> limiteTraspaso(@PathVariable("client") String client) {
		return new ResponseEntity<>(edrExternal.limiteTraspaso(client), HttpStatus.OK);
	}

	@Operation(summary = "Ejecutar traspaso", description = "Ejecuta un traspaso de saldo entre tarjetas.")
	@PostMapping(value = "/api/v1/transfer")
	public ResponseEntity<Object> transfer(@RequestBody(required = false) String cuerpo) {
		return new ResponseEntity<>(edrExternal.ejecutarTraspaso(cuerpo), HttpStatus.OK);
	}

	@Operation(summary = "Afiliado por codigo", description = "Datos de un afiliado de comercio por codigo.")
	@GetMapping(value = "/api/v1/affiliates/{code}")
	public ResponseEntity<Object> afiliadoPorCodigo(@PathVariable("code") String code) {
		return new ResponseEntity<>(edrExternal.afiliadoPorCodigo(code), HttpStatus.OK);
	}

	@Operation(summary = "Afiliados por nombre", description = "Busqueda de afiliados por nombre.")
	@GetMapping(value = "/api/v1/affiliates")
	public ResponseEntity<Object> afiliadoPorNombre(@RequestParam(name = "name", required = false) String name) {
		return new ResponseEntity<>(edrExternal.afiliadoPorNombre(name == null ? "" : name), HttpStatus.OK);
	}

	@Operation(summary = "Estado de pagos de afiliado", description = "Indica si el afiliado tiene pagos habilitados.")
	@GetMapping(value = "/api/v1/affiliates/{code}/payments")
	public ResponseEntity<Object> estadoPagosAfiliado(@PathVariable("code") String code) {
		return new ResponseEntity<>(edrExternal.estadoPagosAfiliado(code), HttpStatus.OK);
	}

	@Operation(summary = "Token buscador de comercios", description = "Genera un token de intercambio para el buscador de comercios.")
	@PostMapping(value = "/buscador-comercios-api/api/v1/auth/generate-exchange-token")
	public ResponseEntity<Object> tokenBuscadorComercios(@RequestBody(required = false) String cuerpo) {
		return new ResponseEntity<>(edrExternal.tokenBuscadorComercios(), HttpStatus.OK);
	}

	// ------------------------------------------------------------------
	// Notificaciones y MFA
	// ------------------------------------------------------------------

	@Operation(summary = "Enviar correo EDG", description = "No envia el correo: imprime su contenido en consola.")
	@PostMapping(value = "/notification/api/v1/Email")
	public ResponseEntity<Object> enviarCorreoEdg(@RequestBody(required = false) String cuerpo) {
		return new ResponseEntity<>(edrExternal.enviarCorreo(cuerpo), HttpStatus.OK);
	}

	@Operation(summary = "MFA: solicitar codigo", description = "Genera un codigo OTP y lo imprime en consola.")
	@PostMapping(value = "/identity/api/v1/users/actions/request-authentication")
	public ResponseEntity<Object> mfaRequest(@RequestBody(required = false) String cuerpo) {
		IEdrExternal.RespuestaExterna r = edrExternal.solicitarMfa(cuerpo);
		return new ResponseEntity<>(r.cuerpo(), r.estado());
	}

	@Operation(summary = "MFA: validar codigo", description = "Valida el codigo OTP emitido por la solicitud MFA.")
	@PostMapping(value = "/identity/api/v1/users/actions/authenticate")
	public ResponseEntity<Object> mfaValidate(@RequestBody(required = false) String cuerpo) {
		IEdrExternal.RespuestaExterna r = edrExternal.validarMfa(cuerpo);
		return new ResponseEntity<>(r.cuerpo(), r.estado());
	}

	// ------------------------------------------------------------------
	// Softtoken
	// ------------------------------------------------------------------

	@Operation(summary = "Softtoken: validar OTP", description = "Valida un OTP de softtoken (siempre valido en el emulador).")
	@PostMapping(value = "/soft-token-mapi/rest/checkValidOtpByUserId")
	public ResponseEntity<Object> softtokenValidarOtp(@RequestBody(required = false) String cuerpo) {
		return new ResponseEntity<>(edrExternal.validarOtpSofttoken(), HttpStatus.OK);
	}

	@Operation(summary = "Softtoken: borrar ILCAT", description = "Borra un dispositivo ILCAT asociado a un usuario.")
	@PostMapping(value = "/soft-token-mapi/rest/deleteIlcatIdByUserId")
	public ResponseEntity<Object> softtokenBorrarIlcat(@RequestBody(required = false) String cuerpo) {
		return new ResponseEntity<>(edrExternal.borrarIlcatSofttoken(), HttpStatus.OK);
	}

	// ------------------------------------------------------------------
	// Commerce (aplicacion Commerce)
	// ------------------------------------------------------------------

	@Operation(summary = "Enviar correo Commerce", description = "Recibe la notificacion y la imprime en consola sin enviarla.")
	@PostMapping(path = "/commerceapps/sendMail")
	public ResponseEntity<Object> sendMail(@RequestBody(required = false) String cuerpo) {
		logger.info("****************************/commerceapps/sendMail****************************");
		edrExternal.enviarCorreo(cuerpo);
		return new ResponseEntity<>(new CommerceMailResponseDTO(), HttpStatus.OK);
	}

	@Operation(summary = "Obtener token Commerce", description = "Emite un token de acceso emulado para una aplicacion Commerce.")
	@PostMapping(path = "/commerceapps/getToken", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE }, produces = { MediaType.APPLICATION_JSON_VALUE })
	public ResponseEntity<Object> getToken(@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/commerceapps/getToken****************************");
		CommerceTokenResponseDTO token = new CommerceTokenResponseDTO();
		token.setAccess_token("1111111222222333334444455555666677788899");
		token.setExpires_in(10);
		token.setToken_type("Emulado");
		return new ResponseEntity<>(token, HttpStatus.OK);
	}

	// ------------------------------------------------------------------
	// Utilidades privadas
	// ------------------------------------------------------------------

	/**
	 * Ejecuta una accion del emulador aplicando la configuracion de endpoint y traduciendo errores.
	 *
	 * @param endpoint ruta logica usada por la configuracion del emulador
	 * @param estadoOk estado HTTP ante exito
	 * @param accion operacion que produce el cuerpo
	 * @return respuesta con cuerpo y headers, o con ErrorData ante fallo
	 */
	private ResponseEntity<Object> ejecutar(String endpoint, HttpStatus estadoOk, Accion accion) {
		HttpHeaders headersTx = new HttpHeaders();
		try {
			configService.evaluateEndpoint(endpoint);
			Object cuerpo = accion.ejecutar(headersTx);
			return new ResponseEntity<>(cuerpo, headersTx, estadoOk);
		} catch (EmulatorException e) {
			return error(HttpStatus.CONFLICT, e.getCode(), e.getMessage(), headersTx);
		} catch (ConfException e) {
			return error(e.getStatus(), e.getCode(), e.getMessage(), headersTx);
		}
	}

	/**
	 * Construye una respuesta de error con el formato ErrorData.
	 *
	 * @param estado codigo HTTP
	 * @param codigo codigo de error
	 * @param mensaje descripcion del error
	 * @param headersTx headers a devolver
	 * @return respuesta de error
	 */
	private ResponseEntity<Object> error(HttpStatus estado, String codigo, String mensaje, HttpHeaders headersTx) {
		ErrorData data = new ErrorData();
		data.setCode(codigo);
		data.setMessage(mensaje);
		return new ResponseEntity<>(data, headersTx, estado);
	}

	/**
	 * Obtiene el requestid recibido o uno generado si no viene.
	 *
	 * @param headers cabeceras de la solicitud
	 * @return identificador de la solicitud
	 */
	private String requestId(HttpHeaders headers) {
		var valores = headers.get(UtilConst.REQUEST_ID);
		return valores == null || valores.isEmpty() ? UUID.randomUUID().toString() : valores.get(0);
	}

	/**
	 * Genera un access_token emulado con el prefijo indicado.
	 *
	 * @param prefijo prefijo del token
	 * @return token generado
	 */
	private String tokenEmulado(String prefijo) {
		StringBuilder token = new StringBuilder(prefijo);
		for (int i = 0; i < 100; i++) {
			token.append("-").append(UUID.randomUUID());
		}
		return token.toString();
	}

	/**
	 * Extrae el identificador que sigue a un marcador de la ruta, sin llaves ni codificacion.
	 *
	 * @param request solicitud HTTP
	 * @param marcador texto que precede al identificador
	 * @return identificador limpio
	 */
	private String idDesdeRuta(HttpServletRequest request, String marcador) {
		String uri = request.getRequestURI();
		String id = uri.substring(uri.indexOf(marcador) + marcador.length());
		id = URLDecoder.decode(id, StandardCharsets.UTF_8);
		return id.replace("{", "").replace("}", "");
	}

	/**
	 * Lee un campo de texto de un cuerpo JSON ya parseado.
	 *
	 * @param cuerpo mapa JSON o null
	 * @param campo nombre del campo
	 * @return valor textual o cadena vacia
	 */
	private String texto(Map<String, Object> cuerpo, String campo) {
		if (cuerpo == null || cuerpo.get(campo) == null) {
			return "";
		}
		return String.valueOf(cuerpo.get(campo));
	}

	/**
	 * Construye los parametros de login a partir del cuerpo (form o JSON) y de las cabeceras.
	 * Los valores del cuerpo prevalecen sobre las cabeceras.
	 *
	 * @param cuerpo texto recibido
	 * @param cabeceras headers recibidos
	 * @return mapa de parametros para el servicio de login
	 */
	private MultiValueMap<String, String> parametrosLogin(String cuerpo, HttpHeaders cabeceras) {
		MultiValueMap<String, String> mapa = new LinkedMultiValueMap<>();
		if (cabeceras != null) {
			cabeceras.forEach((clave, valores) -> mapa.put(clave, new ArrayList<>(valores)));
		}
		if (cuerpo == null || cuerpo.isBlank()) {
			return mapa;
		}
		String texto = cuerpo.trim();
		try {
			if (texto.startsWith("{")) {
				Map<String, Object> json = objectMapper.readValue(texto, Map.class);
				json.forEach((clave, valor) -> mapa.put(clave, new ArrayList<>(java.util.List.of(String.valueOf(valor)))));
			} else {
				for (String par : texto.split("&")) {
					int idx = par.indexOf('=');
					String clave = URLDecoder.decode(idx < 0 ? par : par.substring(0, idx), StandardCharsets.UTF_8);
					String valor = idx < 0 ? "" : URLDecoder.decode(par.substring(idx + 1), StandardCharsets.UTF_8);
					mapa.put(clave, new ArrayList<>(java.util.List.of(valor)));
				}
			}
		} catch (Exception e) {
			logger.warn("Cuerpo de login no interpretable: {}", e.getMessage());
		}
		return mapa;
	}
}
