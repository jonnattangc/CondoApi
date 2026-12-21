package cl.jonnattan.emulator.controllers;


import cl.jonnattan.emulator.dto.AppListConfigurationDTOResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;

import cl.jonnattan.emulator.dto.AppConfigurationRequestDTO;
import cl.jonnattan.emulator.interfaces.IConfigurations;
import cl.jonnattan.emulator.utils.ConfException;
import cl.jonnattan.emulator.utils.UtilConst;
import jakarta.validation.Valid;


/**
 * Controller de configuraci'on de emulador
 * Sirve para configurar como queremos que respondan los servicios
 * ac'a definidos
 *
 * @author Jonnattan Griffiths
 * @since Programa EMULADOR
 * @version 1.0 del 22-06-2020
 *
 */
@RestController
@RequestMapping("/config")
@Tag(name = "Configuración", description = "Administración del comportamiento de los endpoints emulados")
public class AppController {

	private static final Logger logger = LoggerFactory.getLogger(AppController.class);

	private final IConfigurations configService;

	public AppController(IConfigurations configService) {
		this.configService = configService;
	}

	@Operation(summary = "Actualizar configuración", description = "Actualiza la respuesta emulada de un endpoint existente.", responses = {
			@ApiResponse(responseCode = "200", description = "Configuración actualizada", content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
			@ApiResponse(responseCode = "400", description = "Configuración o datos de entrada inválidos", content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))) })
	@PostMapping(value = "/update")
	public ResponseEntity<String> update(@Valid @RequestBody AppConfigurationRequestDTO request) {
		logger.info(UtilConst.LINE);
		HttpStatus status = HttpStatus.OK;
		String success = "Se ha actualizado el endpoint: " + request.getEndPoint();
		try {
			success = configService.updateConfigurations(request);
		} catch (ConfException e) {
			status = e.getStatus();
			success = e.getMessage() + UtilConst.TEXT_TO_ENDPOINT + request.getEndPoint();
		}
		return new ResponseEntity<>(success, status);
	}

	@Operation(summary = "Crear configuración", description = "Crea una configuración de respuesta para un endpoint.", responses = {
			@ApiResponse(responseCode = "200", description = "Configuración creada", content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
			@ApiResponse(responseCode = "400", description = "Configuración o datos de entrada inválidos", content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))) })
	@PostMapping(value = "/create")
	public ResponseEntity<String> create(@Valid @RequestBody AppConfigurationRequestDTO request) {
		logger.info(UtilConst.LINE);
		HttpStatus status = HttpStatus.OK;
		String success = "Se ha creado configuración para endpoint: " + request.getEndPoint();
		try {
			success = configService.createConfigurations(request);
		} catch (ConfException e) {
			status = e.getStatus();
			success = e.getMessage() +  UtilConst.TEXT_TO_ENDPOINT + request.getEndPoint();
		}
		return new ResponseEntity<>(success, status);
	}

	@Operation(summary = "Guardar configuración", description = "Persiste la configuración indicada para un endpoint.", responses = {
			@ApiResponse(responseCode = "200", description = "Configuración guardada", content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))),
			@ApiResponse(responseCode = "400", description = "Configuración o datos de entrada inválidos", content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))) })
	@PostMapping(value = "/save")
	public ResponseEntity<String> save(@Valid @RequestBody AppConfigurationRequestDTO request) {
		logger.info(UtilConst.LINE);
		HttpStatus status = HttpStatus.OK;
		String success = "Se guardará el endpoint: " + request.getEndPoint();
		try {
			success = configService.saveConfigurations(request);
		} catch (ConfException e) {
			status = e.getStatus();
			success = e.getMessage() +  UtilConst.TEXT_TO_ENDPOINT + request.getEndPoint();
		}
		return new ResponseEntity<>(success, status);
	}

	@Operation(summary = "Listar configuraciones", description = "Obtiene todas las configuraciones registradas en el emulador.", responses = {
			@ApiResponse(responseCode = "200", description = "Configuraciones encontradas", content = @Content(schema = @Schema(implementation = AppListConfigurationDTOResponse.class))),
			@ApiResponse(responseCode = "500", description = "Error al consultar las configuraciones", content = @Content) })
	@GetMapping(value = "/list")
	public ResponseEntity<AppListConfigurationDTOResponse> list(){
		logger.info(UtilConst.LINE);
		HttpStatus status = HttpStatus.OK;
		AppListConfigurationDTOResponse response = null;
		try {
			response = configService.getConfigurations();
		} catch (ConfException e) {
			status = e.getStatus();
		}
		return new ResponseEntity<>(response, status);
	}
}
