package cl.jonnattan.emulator.controllers;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

import cl.jonnattan.emulator.dto.ErrorData;
import cl.jonnattan.emulator.dto.ints.IEmulator;
import cl.jonnattan.emulator.dto.user.UserDTO;
import cl.jonnattan.emulator.dto.user.UserListDTOResponse;
import cl.jonnattan.emulator.dto.user.UserSaveResponse;
import cl.jonnattan.emulator.interfaces.IConfigurations;
import cl.jonnattan.emulator.interfaces.IPage;
import cl.jonnattan.emulator.utils.ConfException;
import cl.jonnattan.emulator.utils.EmulatorException;
import cl.jonnattan.emulator.utils.UtilConst;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Controller para solicitudes desde la web personal
 *
 * @author Jonnattan Griffiths
 * @since Programa EMULADOR
 * @version 1.0 del 20-02-2023
 *
 */
@RestController
@RequestMapping("/page")
@Tag(name = "Página personal", description = "Registro y consulta de usuarios de la página personal")
public class PageController {

	private static final Logger logger = LoggerFactory.getLogger(PageController.class);

	private final IPage pageService;
	private final IConfigurations configService;

	public PageController(IPage pageService, IConfigurations configService) {
		this.pageService = pageService;
		this.configService = configService;
	}

	@Operation(summary = "Registrar usuario", description = "Registra un usuario a partir de un formulario URL codificado.", requestBody = @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE, schema = @Schema(implementation = UserDTO.class))), responses = {
			@ApiResponse(responseCode = "200", description = "Usuario registrado", content = @Content(mediaType = MediaType.TEXT_HTML_VALUE, schema = @Schema(implementation = UserSaveResponse.class))),
			@ApiResponse(responseCode = "409", description = "Datos inválidos o usuario duplicado", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@CrossOrigin(origins = "*")
	@PostMapping(path = "/users/save", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE }, produces = {
			MediaType.TEXT_HTML_VALUE })
	public ResponseEntity<IEmulator> save(
			@Parameter(hidden = true) @Valid @RequestParam MultiValueMap<String, String> params,
			@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headers) {
		logger.info(UtilConst.LINE);
		HttpStatus status = HttpStatus.OK;
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		try {
			configService.evaluateEndpoint(request.getRequestURI());
			response = pageService.save(params, headers);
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

	@Operation(summary = "Listar usuarios", description = "Obtiene todos los usuarios registrados.", responses = {
			@ApiResponse(responseCode = "200", description = "Usuarios encontrados", content = @Content(schema = @Schema(implementation = UserListDTOResponse.class))),
			@ApiResponse(responseCode = "409", description = "Error al consultar usuarios", content = @Content(schema = @Schema(implementation = ErrorData.class))) })
	@GetMapping(path = "/users")
	@CrossOrigin(origins = "*")
	public ResponseEntity<IEmulator> getUsers(@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) @RequestHeader HttpHeaders headers) {
		HttpStatus status = HttpStatus.OK;
		IEmulator response = null;
		HttpHeaders headersTx = new HttpHeaders();
		try {
			configService.evaluateEndpoint(request.getRequestURI());
			response = pageService.getUsers(headers);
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

	@Hidden
	@ExceptionHandler({ Exception.class, EmulatorException.class })
	public ResponseEntity<Object> handleException(Exception ex, WebRequest request) {
		Object bodyOfResponse = ex.getMessage();
		logger.info("Salto la Excepción !!!!");
		if (ex instanceof EmulatorException) {
			bodyOfResponse = new ErrorData(((EmulatorException) ex).getCode(), ((EmulatorException) ex).getMessage());
		}
		return new ResponseEntity<>(bodyOfResponse, HttpStatus.CONFLICT);
	}

}
