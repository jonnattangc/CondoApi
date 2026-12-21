package cl.jonnattan.emulator.interfaces;

import java.util.Map;

import org.springframework.http.HttpStatus;

/**
 * Contrato de los servicios externos emulados que consume el backend EDR
 * (EDG, notificaciones, MFA, SSO, buscador de comercios y softtoken).
 */
public interface IEdrExternal {

	/**
	 * Genera un access token OAuth emulado (client_credentials)
	 *
	 * @return mapa con access_token, expires_in, token_type y scope
	 */
	public Map<String, Object> generarAccessToken();

	/**
	 * Detalle de una tarjeta de alimentacion
	 *
	 * @param numeroTarjeta numero de tarjeta consultado
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> detalleTarjeta(String numeroTarjeta);

	/**
	 * Activa una tarjeta de alimentacion
	 *
	 * @param numeroTarjeta numero de tarjeta a activar
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> activarTarjeta(String numeroTarjeta);

	/**
	 * Asigna el PIN a una tarjeta
	 *
	 * @param numeroTarjeta numero de tarjeta
	 * @param pin PIN a registrar
	 * @param rutBeneficiario RUT del beneficiario
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> asignarPin(String numeroTarjeta, String pin, String rutBeneficiario);

	/**
	 * Operaciones registradas de una tarjeta
	 *
	 * @param numeroTarjeta numero de tarjeta
	 * @return cuerpo con data.operations y meta
	 */
	public Map<String, Object> operaciones(String numeroTarjeta);

	/**
	 * Saldo y datos de tarjeta por RUT de beneficiario y ultimos digitos
	 *
	 * @param rutBeneficiario RUT del beneficiario
	 * @param digitos ultimos digitos de la tarjeta
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> saldoTarjeta(String rutBeneficiario, String digitos);

	/**
	 * Informacion de tarjeta para traspasos por RUT de cliente y beneficiario
	 *
	 * @param rutCliente RUT del cliente
	 * @param rutBeneficiario RUT del beneficiario
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> tarjetaPorCliente(String rutCliente, String rutBeneficiario);

	/**
	 * Historial de traspasos de una tarjeta
	 *
	 * @param rutBeneficiario RUT del beneficiario
	 * @param digitos ultimos digitos de la tarjeta
	 * @return cuerpo con data (lista) y meta
	 */
	public Map<String, Object> historialTraspasos(String rutBeneficiario, String digitos);

	/**
	 * Limite de traspaso de un cliente
	 *
	 * @param rutCliente RUT del cliente
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> limiteTraspaso(String rutCliente);

	/**
	 * Ejecuta un traspaso de saldo emulado
	 *
	 * @param cuerpo JSON recibido del backend
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> ejecutarTraspaso(String cuerpo);

	/**
	 * Afiliado de comercio por codigo
	 *
	 * @param codigo codigo del afiliado
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> afiliadoPorCodigo(String codigo);

	/**
	 * Busqueda de afiliados por nombre
	 *
	 * @param nombre texto a buscar
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> afiliadoPorNombre(String nombre);

	/**
	 * Estado de pagos habilitados de un afiliado
	 *
	 * @param codigo codigo del afiliado
	 * @return cuerpo con data y meta
	 */
	public Map<String, Object> estadoPagosAfiliado(String codigo);

	/**
	 * Recibe una notificacion por correo. No envia el correo: imprime el contenido en consola.
	 *
	 * @param cuerpo JSON de la notificacion
	 * @return respuesta de exito
	 */
	public Map<String, Object> enviarCorreo(String cuerpo);

	/**
	 * Solicita un codigo MFA. El codigo OTP se imprime en consola.
	 *
	 * @param cuerpo JSON con rut y producto
	 * @return respuesta con guid y expiracion
	 */
	public RespuestaExterna solicitarMfa(String cuerpo);

	/**
	 * Valida un codigo MFA emitido por {@link #solicitarMfa(String)}
	 *
	 * @param cuerpo JSON con rut, guid y code
	 * @return respuesta de exito o de error MFA
	 */
	public RespuestaExterna validarMfa(String cuerpo);

	/**
	 * Genera un token de busqueda de comercios
	 *
	 * @return mapa con exchangeToken y expiresIn
	 */
	public Map<String, Object> tokenBuscadorComercios();

	/**
	 * Valida un OTP de softtoken (siempre valido en el emulador)
	 *
	 * @return cuerpo ValidateOtpResponse
	 */
	public Map<String, Object> validarOtpSofttoken();

	/**
	 * Borra un dispositivo ILCAT en softtoken
	 *
	 * @return cuerpo DeleteDevice
	 */
	public Map<String, Object> borrarIlcatSofttoken();

	/**
	 * Respuesta HTTP externa con estado y cuerpo explicitos
	 *
	 * @param estado codigo HTTP a devolver
	 * @param cuerpo contenido JSON a devolver
	 */
	public record RespuestaExterna(HttpStatus estado, Map<String, Object> cuerpo) {
	}
}
