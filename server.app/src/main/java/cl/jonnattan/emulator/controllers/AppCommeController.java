package cl.jonnattan.emulator.controllers;

import java.nio.ByteBuffer;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.jonnattan.emulator.dto.CommerceMailRequestDTO;
import cl.jonnattan.emulator.dto.CommerceMailResponseDTO;
import cl.jonnattan.emulator.dto.CommerceTokenResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Controlles respuesta a la APPs Cmc
 *
 * @author Jonnattan Griffiths
 * @since Programa EMULADOR
 * @version 1.0 del 30-09-2020
 *
 */
@RestController
@RequestMapping("/commerceapps")
@Tag(name = "Commerce", description = "Servicios emulados de notificaciones y tokens para aplicaciones Commerce")
public class AppCommeController {

	private static final Logger logger = LoggerFactory.getLogger(AppCommeController.class);

	@Operation(summary = "Enviar correo", description = "Recibe una notificación Commerce y emula el envío de correo.", requestBody = @RequestBody(required = false, description = "Datos de seguridad y notificación", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = CommerceMailRequestDTO.class))), responses = {
			@ApiResponse(responseCode = "200", description = "Notificación recibida", content = @Content(schema = @Schema(implementation = CommerceMailResponseDTO.class))) })
	@PostMapping(path = "/sendMail")
	public ResponseEntity<CommerceMailResponseDTO> sendMail(@Parameter(hidden = true) HttpServletRequest request,
			@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		CommerceMailResponseDTO response = new CommerceMailResponseDTO();
		logger.info("****************************/commerceapps/sendMail****************************");

		try {
			int dato = -1;
			ServletInputStream sis = request.getInputStream();
			ByteBuffer bb = ByteBuffer.allocate(1024);
			while ((dato = sis.read()) != -1) {
				bb.put((byte) dato);
			}
			bb.flip();
			int len = bb.remaining();
			String body = "";
			if (len > 0) {
				byte[] bytes = new byte[len];
				bb.get(bytes);
				body = new String(bytes);
			}
			logger.info("Body is %s {}", body);
		} catch (Exception e) {
			logger.error("Error: ", e);
		}

		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@Operation(summary = "Obtener token Commerce", description = "Emite un token de acceso emulado para una aplicación Commerce.", requestBody = @RequestBody(required = false, description = "Formulario de autenticación; puede enviarse vacío", content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE)), responses = {
			@ApiResponse(responseCode = "200", description = "Token generado", content = @Content(schema = @Schema(implementation = CommerceTokenResponseDTO.class))) })
	@PostMapping(path = "/getToken", consumes = { MediaType.APPLICATION_FORM_URLENCODED_VALUE }, produces = {
			MediaType.APPLICATION_JSON_VALUE })
	public ResponseEntity<CommerceTokenResponseDTO> getToken(
			@Parameter(hidden = true) @RequestHeader MultiValueMap<String, String> headersRx) {
		logger.info("****************************/commerceapps/getToken****************************");
		CommerceTokenResponseDTO token = new CommerceTokenResponseDTO();
		token.setAccess_token("1111111222222333334444455555666677788899");
		token.setExpires_in(10);
		token.setToken_type("Emnulado");
		return new ResponseEntity<>(token, HttpStatus.OK);
	}
}
