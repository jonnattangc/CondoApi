package cl.jonnattan.emulator.controllers;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.jonnattan.emulator.dto.EdrPayAuthorizeRequestDTO;
import cl.jonnattan.emulator.dto.EdrPaymentAuthorizeResponseDTO;
import cl.jonnattan.emulator.dto.EdrPaymentCreateCryptogramRequestDTO;
import cl.jonnattan.emulator.dto.EdrPaymentCreateCryptogramResponseDTO;
import cl.jonnattan.emulator.dto.EdrPaymentLogonRequestDTO;
import cl.jonnattan.emulator.dto.EdrPaymentLogonResponseDTO;
import cl.jonnattan.emulator.dto.EdrPaymentReverseRequestDTO;
import cl.jonnattan.emulator.dto.EdrPaymentReverseResponseDTO;
import cl.jonnattan.emulator.dto.EdrTokenEnrollResponseDTO;
import cl.jonnattan.emulator.dto.EdrTokenEnrollmentRequestDTO;
import cl.jonnattan.emulator.dto.EdrTokenGetDigitalPanRequestDTO;
import cl.jonnattan.emulator.dto.EdrTokenGetDigitalPanResponseDTO;
import cl.jonnattan.emulator.dto.EdrTokenGetTokenResponseDTO;
import cl.jonnattan.emulator.dto.EdrTokenLogonRequestDTO;
import cl.jonnattan.emulator.dto.EdrTokenLogonResponseDTO;
import cl.jonnattan.emulator.dto.ErrorData;
import cl.jonnattan.emulator.dto.ints.IEmulator;
import cl.jonnattan.emulator.interfaces.ICard;
import cl.jonnattan.emulator.interfaces.IConfigurations;
import cl.jonnattan.emulator.interfaces.IPrm;
import cl.jonnattan.emulator.interfaces.ITransactions;
import cl.jonnattan.emulator.interfaces.ITrm;
import cl.jonnattan.emulator.utils.ConfException;
import cl.jonnattan.emulator.utils.EmulatorException;
import cl.jonnattan.emulator.utils.UtilConst;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Controlles principal de emulador
 *
 * @author Jonnattan Griffiths
 * @since Programa EMULADOR
 * @version 1.0 del 22-06-2020
 *
 */
@RestController
@RequestMapping("/")
@Tag(name = "Pagos y tokenización", description = "Servicios TecApi para pagos, reversas, tokens y criptogramas")
public class CetipaController {

	private static final Logger logger = LoggerFactory.getLogger(CetipaController.class);

	private final ITransactions transactionService;
	private final ITrm trmService;
	private final IPrm prmService;
	private final ICard cardService;
	private final IConfigurations configService;

	public CetipaController(ITransactions transactionService, ITrm trmService, IPrm prmService, ICard cardService,
			IConfigurations configService) {
		this.transactionService = transactionService;
		this.trmService = trmService;
		this.prmService = prmService;
		this.cardService = cardService;
		this.configService = configService;
	}

	/**
	 * Autorizar transaccion
	 *
	 * @param transaction
	 * @param headersRx
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Autorizar pago", description = "Autoriza una transacción y registra sus datos en el emulador.", responses = {
			@ApiResponse(responseCode = "200", description = "Pago autorizado", headers = @Header(name = "location", description = "Ubicación emulada de la autorización"), content = @Content(schema = @Schema(implementation = EdrPaymentAuthorizeResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "No fue posible autorizar el pago", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@PostMapping(value = "/pay/ptm/v1/authorizations")
	public ResponseEntity<IEmulator> authorizations(@Valid @RequestBody EdrPayAuthorizeRequestDTO transaction,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/pay/ptm/v1/authorizations****************************");

		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/pay/ptm/v1/authorizations");
			response = transactionService.createTransaction(transaction, headersRx);
			headersTx.add("location", "EMULATOR/APITEC/authorizations/EMULATOR-ID-HEADER");
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}
		return new ResponseEntity<>(response, headersTx, status);
	}

	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Reversar pago", description = "Anula una transacción previamente autorizada y restaura el saldo de la tarjeta.", responses = {
			@ApiResponse(responseCode = "200", description = "Pago reversado", headers = @Header(name = "requestid", description = "Identificador de la solicitud original"), content = @Content(schema = @Schema(implementation = EdrPaymentReverseResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "Transacción inexistente o en estado inválido", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@PostMapping(value = "/pay/ptm/v1/voids")
	public ResponseEntity<IEmulator> reverse(@Valid @RequestBody EdrPaymentReverseRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/pay/ptm/v1/voids****************************");
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		// Se pasa el mismo requestid
		String id = headersRx.get(UtilConst.REQUEST_ID).get(0);
		headersTx.add(UtilConst.REQUEST_ID, id);
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/pay/ptm/v1/voids");
			response = transactionService.reverseTransaction(request, headersRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}

		return new ResponseEntity<>(response, headersTx, status);
	}

	/**
	 * Enrola una tarjeta en apitec.
	 *
	 * @param request
	 * @param headersRx
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Enrolar dispositivo", description = "Enrola una tarjeta y un dispositivo para su posterior tokenización.", responses = {
			@ApiResponse(responseCode = "200", description = "Dispositivo enrolado", content = @Content(schema = @Schema(implementation = EdrTokenEnrollResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "No fue posible enrolar el dispositivo", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@PostMapping(value = "/tsp/ttm/v1/enrollments")
	public ResponseEntity<IEmulator> deviceEnroll(@Valid @RequestBody EdrTokenEnrollmentRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/enrollments****************************");
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/tsp/ttm/v1/enrollments");
			response = cardService.enrollDevice(request, headersRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}

		return new ResponseEntity<>(response, headersTx, status);
	}

	/**
	 *
	 * @param request
	 * @param headersRx
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Buscar tarjeta digital", description = "Obtiene los datos de la tarjeta asociada a una búsqueda PAR.", responses = {
			@ApiResponse(responseCode = "200", description = "Tarjeta encontrada", content = @Content(schema = @Schema(implementation = EdrTokenGetDigitalPanResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "No fue posible recuperar la tarjeta", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@PostMapping(value = "/tsp/ttm/v1/par/search")
	public ResponseEntity<IEmulator> deviceSearch(@Valid @RequestBody EdrTokenGetDigitalPanRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/par/search****************************");
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/tsp/ttm/v1/par/search");
			response = cardService.cardSearch(request, headersRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}

		return new ResponseEntity<>(response, headersTx, status);
	}

	/**
	 *
	 * @param request
	 * @param headersRx
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Consultar token", description = "Obtiene el estado y los datos de un token registrado.", responses = {
			@ApiResponse(responseCode = "200", description = "Token encontrado", content = @Content(schema = @Schema(implementation = EdrTokenGetTokenResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "Token inexistente o inválido", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@GetMapping(value = "/tsp/ttm/v1/tokens/{token}")
	public ResponseEntity<IEmulator> getToken(
			@Parameter(description = "Identificador del token", required = true) @PathVariable String token,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/tokens/{token}****************************");
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/tsp/ttm/v1/tokens/{token}");
			response = cardService.getToken(token, headersRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}
		return new ResponseEntity<>(response, headersTx, status);
	}

	/**
	 *
	 * @param request
	 * @param headersRx
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Confirmar adquisición de token", description = "Notifica que el solicitante adquirió el token indicado.", responses = {
			@ApiResponse(responseCode = "200", description = "Adquisición confirmada", content = @Content(schema = @Schema(implementation = String.class))) })
	@PostMapping(value = "/tsp/ttm/v1/tokens/{token}/acquired")
	public ResponseEntity<String> getAcquire(
			@Parameter(description = "Identificador del token adquirido", required = true) @PathVariable String token,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headerRx) {
		logger.info("****************************/tsp/ttm/v1/tokens/{token}/acquired****************************");

		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;

		String requestid = headerRx.get(UtilConst.REQUEST_ID).get(0);
		String clientId = headerRx.get(UtilConst.CLIENT_ID).get(0);
		String accessToken = headerRx.get(UtilConst.ACCESS_TOKEN).get(0);

		logger.info("requestid   : {}", requestid);
		logger.info("client_id   : {}", clientId);
		logger.info("access_token: {}", accessToken);
		logger.info("token       : {}", token);

		return new ResponseEntity<>("OK", headersTx, status);
	}

	/**
	 *
	 * @param requestor
	 * @param request
	 * @param header
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Iniciar sesión PRM", description = "Autentica un solicitante de pagos y entrega un access_token en el header de respuesta.", responses = {
			@ApiResponse(responseCode = "200", description = "Sesión PRM iniciada", headers = @Header(name = "access_token", description = "Token para las siguientes llamadas PRM", required = true), content = @Content(schema = @Schema(implementation = EdrPaymentLogonResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "Credenciales o solicitud inválidas", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@PostMapping(value = "/pay/prm/v1/requestors/{requestor}/logon")
	public ResponseEntity<IEmulator> logingout(
			@Parameter(description = "Identificador del solicitante de pagos", required = true) @PathVariable String requestor,
			@RequestBody EdrPaymentLogonRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders header) {
		logger.info("****************************/pay/prm/v1/requestors/{requestor}/logon****************************");
		IEmulator response = null;
		HttpStatus status = HttpStatus.OK;
		HttpHeaders headersTx = new HttpHeaders();
		try {
			configService.evaluateEndpoint("/pay/prm/v1/requestors/{requestor}/logon");
			response = prmService.logon(requestor, header, request);
			// Este token es muy importante. Apitec lo cambi'o hace poco a un valor m'as
			// grande

			StringBuilder accessToken = new StringBuilder("EMULATOR-PAYMENT");
			for (int i = 0; i < 100; i++) {
				accessToken.append("-").append(UUID.randomUUID().toString());
			}

			headersTx.add(UtilConst.ACCESS_TOKEN, accessToken.toString());
			logger.info("PRM Response Header[access_token]: {}", accessToken);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}
		return new ResponseEntity<>(response, headersTx, status);
	}

	/**
	 *
	 * @param requestor
	 * @param request
	 * @param headersRx
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Iniciar sesión TRM", description = "Autentica un solicitante de tokens y entrega un access_token en el header de respuesta.", responses = {
			@ApiResponse(responseCode = "200", description = "Sesión TRM iniciada", headers = @Header(name = "access_token", description = "Token para las siguientes llamadas TRM", required = true), content = @Content(schema = @Schema(implementation = EdrTokenLogonResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "Credenciales o solicitud inválidas", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@PostMapping(value = "/tsp/trm/v1/requestors/{requestor}/logon")
	public ResponseEntity<IEmulator> logingout(
			@Parameter(description = "Identificador del solicitante de tokens", required = true) @PathVariable String requestor,
			@RequestBody EdrTokenLogonRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/trm/v1/requestors/{requestor}/logon****************************");
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/tsp/trm/v1/requestors/{requestor}/logon");
			response = trmService.logon(requestor, headersRx, request);


			StringBuilder accessToken = new StringBuilder("EMULATOR-TOKEN");
			for (int i = 0; i < 100; i++) {
				accessToken.append("-").append(UUID.randomUUID().toString());
			}

			headersTx.add(UtilConst.ACCESS_TOKEN, accessToken.toString());
			logger.info("TRM Response Header[access_token]: {}", accessToken);

		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}
		return new ResponseEntity<>(response, headersTx, status);
	}

	/**
	 * Obtiene los datos relacionados con el criptograma
	 *
	 * @param token
	 * @param request
	 * @param headersRx
	 * @return
	 */
	@Operation(parameters = {
			@Parameter(name = "requestid", in = ParameterIn.HEADER, description = "Identificador único de la solicitud"),
			@Parameter(name = "client_id", in = ParameterIn.HEADER, description = "Identificador del cliente solicitante"),
			@Parameter(name = "access_token", in = ParameterIn.HEADER, description = "Token de acceso entregado durante el logon") }, summary = "Generar criptograma", description = "Genera un criptograma para autorizar operaciones con el token indicado.", responses = {
			@ApiResponse(responseCode = "200", description = "Criptograma generado", content = @Content(schema = @Schema(implementation = EdrPaymentCreateCryptogramResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "No fue posible generar el criptograma", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@PostMapping(value = "/tsp/ttm/v1/tokens/{token}/cryptograms")
	public ResponseEntity<IEmulator> cryptograms(
			@Parameter(description = "Identificador del token", required = true) @PathVariable String token,
			@RequestBody EdrPaymentCreateCryptogramRequestDTO request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headersRx) {
		logger.info("****************************/tsp/ttm/v1/tokens/{token}/cryptograms****************************");
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/tsp/ttm/v1/tokens/{token}/cryptograms");
			response = transactionService.createCriptogram(request, headersRx, token);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		} catch (ConfException e) {
			status = e.getStatus();
			response = new ErrorData();
			((ErrorData) response).setCode(e.getCode());
			((ErrorData) response).setMessage(e.getMessage());
		}
		return new ResponseEntity<>(response, headersTx, status);
	}

}
