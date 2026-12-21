package cl.jonnattan.emulator.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.jonnattan.emulator.dto.ActivatePaymentMethodResponseDTO;
import cl.jonnattan.emulator.dto.ErrorData;
import cl.jonnattan.emulator.dto.GetPaymentMethodInfoResponseDTO;
import cl.jonnattan.emulator.dto.ints.IEmulator;
import cl.jonnattan.emulator.interfaces.ICard;
import cl.jonnattan.emulator.interfaces.IConfigurations;
import cl.jonnattan.emulator.utils.ConfException;
import cl.jonnattan.emulator.utils.EmulatorException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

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
@Tag(name = "EDR-EGD - Tarjetas", description = "Consulta y activación de tarjetas de alimentación")
public class EdrEgdController {

	private static final Logger logger = LoggerFactory.getLogger(EdrEgdController.class);

	private final ICard cardService;
	private final IConfigurations configService;

	public EdrEgdController(ICard cardService, IConfigurations configService) {
		this.cardService = cardService;
		this.configService = configService;
	}

	@Operation(summary = "Procesar tarjeta de alimentación", description = "Consulta una tarjeta o ejecuta una acción sobre ella según la subruta recibida.", parameters = {
			@Parameter(name = "Authorization", in = ParameterIn.HEADER, required = true, description = "Token Bearer y perfil de la tarjeta"),
			@Parameter(name = "X-Client-Id", in = ParameterIn.HEADER, required = true, description = "Identificador del cliente"),
			@Parameter(name = "X-Client-Secret", in = ParameterIn.HEADER, required = true, description = "Secreto del cliente") }, responses = {
			@ApiResponse(responseCode = "200", description = "Tarjeta procesada", content = @Content(schema = @Schema(oneOf = { GetPaymentMethodInfoResponseDTO.class, ActivatePaymentMethodResponseDTO.class }))),
			@ApiResponse(responseCode = "409", description = "Error al procesar la tarjeta", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@RequestMapping(value = "/api/v1/foods/cards/**")
	public ResponseEntity<IEmulator> edgCardSearch(@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headerRx) {
		logger.info("****************************/api/v1/foods/cards******************************");

		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		HttpStatus status = HttpStatus.OK;
		try {
			configService.evaluateEndpoint("/api/v1/foods/cards");
			response = cardService.processTNP(request, headerRx);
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
