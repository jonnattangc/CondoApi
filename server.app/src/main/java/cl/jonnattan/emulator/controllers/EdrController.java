package cl.jonnattan.emulator.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.jonnattan.emulator.interfaces.IConfigurations;
import cl.jonnattan.emulator.interfaces.IEdr;
import cl.jonnattan.emulator.utils.ConfException;
import cl.jonnattan.emulator.utils.EmulatorException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Controlles principal de emulador
 *
 * @author Jonnattan Griffiths
 * @since Programa EMULADOR
 * @version 1.0 del 22-06-2020
 *
 */
@RestController
@RequestMapping("/edr")
@Tag(name = "EDR - Autenticación", description = "Endpoints de autenticación emulada para Edenred y JUNAEB")
public class EdrController {

	private static final Logger logger = LoggerFactory.getLogger(EdrController.class);

	private final IEdr edrService;
	private final IConfigurations configService;

	public EdrController(IEdr edrService, IConfigurations configService) {
		this.edrService = edrService;
		this.configService = configService;
	}

	@Operation(summary = "Probar autenticación EDR", description = "Endpoint de prueba para formularios de autenticación sin navegador.", parameters = @Parameter(name = "realm", in = ParameterIn.HEADER, description = "Dominio de autenticación"), requestBody = @RequestBody(required = false, content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE)), responses = {
			@ApiResponse(responseCode = "200", description = "Solicitud de prueba recibida", content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE, schema = @Schema(implementation = String.class))) })
	@PostMapping(path = "/login/tickettest", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE }, produces = { MediaType.APPLICATION_FORM_URLENCODED_VALUE })
	public ResponseEntity<String> handleNonBrowserSubmissions(
			@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/login/ticket****************************");
		logger.info("REALM: {}", headersRx.get("realm"));
		return new ResponseEntity<>("Thank you for submitting feedback", HttpStatus.OK);
	}

	@Operation(summary = "Autenticar en EDR", description = "Emula el flujo de login de Edenred y retorna el ticket correspondiente.", parameters = @Parameter(name = "realm", in = ParameterIn.HEADER, description = "Dominio de autenticación"), requestBody = @RequestBody(required = false, content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE)), responses = {
			@ApiResponse(responseCode = "200", description = "Autenticación exitosa", content = @Content(schema = @Schema(implementation = String.class))),
			@ApiResponse(responseCode = "409", description = "No fue posible autenticar la solicitud", content = @Content(schema = @Schema(implementation = String.class))) })
	@PostMapping(value = "/login/ticket", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE })
	public ResponseEntity<String> loginTicket(
			@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/login/ticket****************************");

		String response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/login/ticket");
			response = edrService.loginEdenred(headersRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = e.getMessage();
		} catch (ConfException e) {
			status = e.getStatus();
			response = e.getMessage();
		}
		return new ResponseEntity<>(response, headersTx, status);
	}

	@Operation(summary = "Autenticar en JUNAEB", description = "Emula el flujo de login para el servicio JUNAEB.", parameters = @Parameter(name = "realm", in = ParameterIn.HEADER, description = "Dominio de autenticación"), requestBody = @RequestBody(required = false, content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE)), responses = {
			@ApiResponse(responseCode = "200", description = "Autenticación exitosa", content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE, schema = @Schema(implementation = String.class))),
			@ApiResponse(responseCode = "409", description = "No fue posible autenticar la solicitud", content = @Content(schema = @Schema(implementation = String.class))) })
	@PostMapping(value = "/login/beanuj", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE }, produces = { MediaType.APPLICATION_FORM_URLENCODED_VALUE })
	public ResponseEntity<String> loginJunaeb(
			@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/login/beanuj****************************");

		String response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/login/beanuj");
			response = edrService.loginEdenred(headersRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = e.getMessage();
		} catch (ConfException e) {
			status = e.getStatus();
			response = e.getMessage();
		}
		return new ResponseEntity<>(response, headersTx, status);
	}

}
