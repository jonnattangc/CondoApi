package cl.jonnattan.emulator.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import cl.jonnattan.emulator.dto.neighbour.NeighbourRequestDTO;
import cl.jonnattan.emulator.dto.neighbour.ValidateImeiResponseDTO;
import cl.jonnattan.emulator.interfaces.INeighbours;
import cl.jonnattan.emulator.utils.EmulatorException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Controller que atiende la app m'ovil de condominio para validar
 * y registrar vecinos por IMEI
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0 del 06-07-2026
 *
 */
@RestController
@Tag(name = "Condominio - Vecinos", description = "Validación y registro de vecinos mediante IMEI")
public class NeighbourController {

	private static final Logger logger = LoggerFactory.getLogger(NeighbourController.class);

	private final INeighbours neighbourService;

	public NeighbourController(INeighbours neighbourService) {
		this.neighbourService = neighbourService;
	}

	@Operation(summary = "Validar IMEI", description = "Valida el token móvil y obtiene los datos del vecino asociado al IMEI.", security = @SecurityRequirement(name = "mobileAuth"), responses = {
			@ApiResponse(responseCode = "200", description = "Vecino validado", content = @Content(schema = @Schema(implementation = ValidateImeiResponseDTO.class))),
			@ApiResponse(responseCode = "401", description = "Token de autorización inválido o ausente", content = @Content),
			@ApiResponse(responseCode = "404", description = "No existe un vecino asociado al IMEI", content = @Content) })
	@GetMapping(value = "/validate/{imei}")
	public ResponseEntity<ValidateImeiResponseDTO> validate(
			@Parameter(description = "Identificador IMEI del dispositivo", example = "123456789012345", required = true) @PathVariable String imei,
			@Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization) {
		logger.info("Rcv GET validate IMEI: {}", imei);
		HttpStatus status = HttpStatus.OK;
		ValidateImeiResponseDTO response = null;
		try {
			response = neighbourService.validateImei(imei, authorization);
		} catch (EmulatorException e) {
			status = "404".equals(e.getCode()) ? HttpStatus.NOT_FOUND : HttpStatus.UNAUTHORIZED;
		}
		return new ResponseEntity<>(response, status);
	}

	@Operation(summary = "Registrar vecino", description = "Registra o actualiza un vecino y su dispositivo. Requiere imei (hash SHA-256 hex), kem_ct (ML-KEM-768, Base64) y key_id; si el imei ya existe reemplaza la clave.", responses = {
			@ApiResponse(responseCode = "201", description = "Vecino registrado", content = @Content(schema = @Schema(implementation = Boolean.class))),
			@ApiResponse(responseCode = "400", description = "Datos del vecino inválidos", content = @Content),
			@ApiResponse(responseCode = "409", description = "El vecino o dispositivo ya existe", content = @Content(schema = @Schema(implementation = Boolean.class))) })
	@PostMapping(value = "/save")
	public ResponseEntity<Boolean> save(@Valid @RequestBody NeighbourRequestDTO request) {
		logger.info("Rcv POST save neighbour: {}", request.getImei());
		HttpStatus status = HttpStatus.CREATED;
		Boolean saved = Boolean.FALSE;
		try {
			saved = neighbourService.saveNeighbour(request);
		} catch (EmulatorException e) {
			status = "400".equals(e.getCode()) ? HttpStatus.BAD_REQUEST : HttpStatus.CONFLICT;
		}
		return new ResponseEntity<>(saved, status);
	}
}
