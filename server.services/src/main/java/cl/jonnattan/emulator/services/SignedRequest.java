package cl.jonnattan.emulator.services;

import java.util.List;

/**
 * Datos de una peticion firmada por la app movil.
 *
 * @param deviceHash     cabecera X-Device-Hash
 * @param method         metodo HTTP
 * @param candidatePaths paths aceptables (con y sin context-path) contra los que se firma
 * @param timestamp      cabecera X-Timestamp (segundos epoch)
 * @param nonce          cabecera X-Nonce
 * @param signature      cabecera X-Signature (Base64 estandar)
 * @param body           cuerpo crudo de la peticion
 */
public record SignedRequest(String deviceHash, String method, List<String> candidatePaths, String timestamp,
		String nonce, String signature, byte[] body) {
}
