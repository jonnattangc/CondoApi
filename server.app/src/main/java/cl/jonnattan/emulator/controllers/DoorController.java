package cl.jonnattan.emulator.controllers;

import java.io.IOException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.jonnattan.emulator.dto.door.DoorRequestDTO;
import cl.jonnattan.emulator.dto.door.DoorResponseDTO;
import cl.jonnattan.emulator.interfaces.IDoors;
import cl.jonnattan.emulator.services.SignedRequest;
import cl.jonnattan.emulator.utils.EmulatorException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Controller que atiende la apertura de puertas desde la app m'ovil
 * de condominio
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0 del 06-07-2026
 *
 */
@RestController
@RequestMapping("/door")
@Tag(name = "Condominio - Puertas", description = "Operaciones de apertura de puertas desde la aplicación móvil")
public class DoorController {

	private static final Logger logger = LoggerFactory.getLogger(DoorController.class);

	private final IDoors doorService;

	private final ObjectMapper objectMapper;

	public DoorController(IDoors doorService, ObjectMapper objectMapper) {
		this.doorService = doorService;
		this.objectMapper = objectMapper;
	}

	@Operation(summary = "Abrir una puerta", description = "Valida el token móvil, la firma HMAC del dispositivo (X-Device-Hash, X-Timestamp, X-Nonce, X-Signature) y el estado del vecino antes de abrir la puerta indicada.", security = @SecurityRequirement(name = "mobileAuth"), responses = {
			@ApiResponse(responseCode = "200", description = "Resultado de la apertura", content = @Content(schema = @Schema(implementation = DoorResponseDTO.class))),
			@ApiResponse(responseCode = "400", description = "Datos de la puerta inválidos", content = @Content),
			@ApiResponse(responseCode = "401", description = "Token de autorización inválido o ausente", content = @Content(schema = @Schema(implementation = DoorResponseDTO.class))) })
	@PostMapping(value = "/open")
	public ResponseEntity<DoorResponseDTO> open(@RequestBody byte[] rawBody, HttpServletRequest httpRequest,
			@Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
			@Parameter(description = "Hash del dispositivo (hex)") @RequestHeader(value = "X-Device-Hash", required = false) String deviceHash,
			@Parameter(description = "Segundos epoch") @RequestHeader(value = "X-Timestamp", required = false) String timestamp,
			@Parameter(description = "16 bytes aleatorios en Base64url sin padding") @RequestHeader(value = "X-Nonce", required = false) String nonce,
			@Parameter(description = "HMAC-SHA256 en Base64 estandar") @RequestHeader(value = "X-Signature", required = false) String signature) {
		DoorResponseDTO response = new DoorResponseDTO();
		response.setOpened(Boolean.FALSE);
		DoorRequestDTO request = parseBody(rawBody);
		if (request == null) {
			return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
		}
		logger.info("Rcv POST door open");
		SignedRequest signed = new SignedRequest(deviceHash, httpRequest.getMethod(), candidatePaths(httpRequest),
				timestamp, nonce, signature, rawBody);
		HttpStatus status = HttpStatus.OK;
		try {
			response = doorService.openDoor(request, authorization, signed);
		} catch (EmulatorException e) {
			status = HttpStatus.UNAUTHORIZED;
		}
		return new ResponseEntity<>(response, status);
	}

	/** Parsea el cuerpo crudo; retorna null si no es JSON valido. */
	private DoorRequestDTO parseBody(byte[] rawBody) {
		try {
			return objectMapper.readValue(rawBody, DoorRequestDTO.class);
		} catch (IOException e) {
			return null;
		}
	}

	/**
	 * Paths contra los que puede estar firmada la peticion: sin context-path
	 * (/door/open) y con el (/emulator/door/open).
	 */
	private static List<String> candidatePaths(HttpServletRequest httpRequest) {
		String uri = httpRequest.getRequestURI();
		String context = httpRequest.getContextPath();
		String withoutContext = (context != null && !context.isEmpty() && uri.startsWith(context))
				? uri.substring(context.length())
				: uri;
		return withoutContext.equals(uri) ? List.of(uri) : List.of(withoutContext, uri);
	}
}
