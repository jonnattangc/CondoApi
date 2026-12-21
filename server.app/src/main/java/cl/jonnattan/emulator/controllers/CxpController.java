package cl.jonnattan.emulator.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.jonnattan.emulator.dto.cxp.CxpResponseDTO;
import cl.jonnattan.emulator.dto.cxp.ICxpResponse;
import cl.jonnattan.emulator.interfaces.ICxp;
import cl.jonnattan.emulator.utils.EmulatorException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Controlles de conf de emulador
 *
 * @author Jonnattan Griffiths
 * @since Programa EMULADOR
 * @version 1.0 del 11-05-2021
 *
 */
@RestController
@RequestMapping("/cxp")
@Tag(name = "CXP", description = "Proxy emulado para servicios Chilexpress")
public class CxpController {

	private static final Logger logger = LoggerFactory.getLogger(CxpController.class);

	private final ICxp cxpService;

	public CxpController(ICxp cxpService) {
		this.cxpService = cxpService;
	}

	@Operation(summary = "Reenviar solicitud POST a CXP", description = "Procesa cualquier subruta de /cxp y emula la respuesta del backend configurado.", requestBody = @RequestBody(required = false, description = "Cuerpo JSON reenviado al servicio CXP", content = @Content(schema = @Schema(type = "object"))), responses = {
			@ApiResponse(responseCode = "200", description = "Respuesta del servicio CXP", content = @Content(schema = @Schema(implementation = CxpResponseDTO.class))),
			@ApiResponse(responseCode = "409", description = "Error al procesar la solicitud CXP", content = @Content(schema = @Schema(implementation = CxpResponseDTO.class))) })
	@PostMapping(value = "/**")
	public ResponseEntity<ICxpResponse> postCxp(@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headerRx) {
		logger.info("Rcv POST Msg from CXP");
		HttpStatus status = HttpStatus.OK;
		ICxpResponse response = null;
		try {
			response = cxpService.processPostRequest(request, headerRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = new CxpResponseDTO();
			((CxpResponseDTO)response).setStatusCode( -1 );
			((CxpResponseDTO)response).setStatusDescription( e.getMessage() );
			((CxpResponseDTO)response).setErrors( null );
			((CxpResponseDTO)response).setData( null );
		}

		return new ResponseEntity<>(response, status);
	}

	@Operation(summary = "Reenviar solicitud GET a CXP", description = "Procesa cualquier subruta de /cxp y retorna la respuesta de texto del backend configurado.", responses = {
			@ApiResponse(responseCode = "200", description = "Respuesta del servicio CXP", content = @Content(schema = @Schema(implementation = String.class))),
			@ApiResponse(responseCode = "409", description = "Error al procesar la solicitud CXP", content = @Content(schema = @Schema(implementation = String.class))) })
	@GetMapping(value = "/**")
	public ResponseEntity<String> getCxp(@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headerRx) {
		logger.info("Rcv GET msg from CXP");
		HttpStatus status = HttpStatus.OK;
		String response = "Ok";
		try {
			response = cxpService.processGetRequest(request, headerRx);
		} catch (EmulatorException e) {
			status = HttpStatus.CONFLICT;
			response = e.getMessage();
		}
		return new ResponseEntity<>(response, status);
	}
}
