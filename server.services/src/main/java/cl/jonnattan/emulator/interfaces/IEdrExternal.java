package cl.jonnattan.emulator.interfaces;

import java.util.Map;

import org.springframework.http.HttpStatus;

import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Contrato de los servicios externos emulados que consume el backend EDR
 * (EDG, notificaciones, MFA, SSO, buscador de comercios y softtoken).
 */
public interface IEdrExternal {

	/**
	 * Genera un access token OAuth emulado (client_credentials)
	 *
	 * @return mapa con access_token, expires_in, token_type y scope
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> generarAccessToken() throws EmulatorException;

	/**
	 * Detalle de una tarjeta de alimentacion
	 *
	 * @param numeroTarjeta numero de tarjeta consultado
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> detalleTarjeta(String numeroTarjeta) throws EmulatorException;

	/**
	 * Activa una tarjeta de alimentacion
	 *
	 * @param numeroTarjeta numero de tarjeta a activar
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> activarTarjeta(String numeroTarjeta) throws EmulatorException;

	/**
	 * Asigna el PIN a una tarjeta
	 *
	 * @param numeroTarjeta numero de tarjeta
	 * @param pin PIN a registrar
	 * @param rutBeneficiario RUT del beneficiario
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> asignarPin(String numeroTarjeta, String pin, String rutBeneficiario)
			throws EmulatorException;

	/**
	 * Operaciones registradas de una tarjeta
	 *
	 * @param numeroTarjeta numero de tarjeta
	 * @return cuerpo con data.operations y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> operaciones(String numeroTarjeta) throws EmulatorException;

	/**
	 * Saldo y datos de tarjeta por RUT de beneficiario y ultimos digitos
	 *
	 * @param rutBeneficiario RUT del beneficiario
	 * @param digitos ultimos digitos de la tarjeta
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> saldoTarjeta(String rutBeneficiario, String digitos) throws EmulatorException;

	/**
	 * Informacion de tarjeta para traspasos por RUT de cliente y beneficiario
	 *
	 * @param rutCliente RUT del cliente
	 * @param rutBeneficiario RUT del beneficiario
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> tarjetaPorCliente(String rutCliente, String rutBeneficiario) throws EmulatorException;

	/**
	 * Historial de traspasos de una tarjeta
	 *
	 * @param rutBeneficiario RUT del beneficiario
	 * @param digitos ultimos digitos de la tarjeta
	 * @return cuerpo con data (lista) y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> historialTraspasos(String rutBeneficiario, String digitos) throws EmulatorException;

	/**
	 * Limite de traspaso de un cliente
	 *
	 * @param rutCliente RUT del cliente
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> limiteTraspaso(String rutCliente) throws EmulatorException;

	/**
	 * Ejecuta un traspaso de saldo emulado
	 *
	 * @param cuerpo JSON recibido del backend
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> ejecutarTraspaso(String cuerpo) throws EmulatorException;

	/**
	 * Afiliado de comercio por codigo
	 *
	 * @param codigo codigo del afiliado
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> afiliadoPorCodigo(String codigo) throws EmulatorException;

	/**
	 * Busqueda de afiliados por nombre
	 *
	 * @param nombre texto a buscar
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> afiliadoPorNombre(String nombre) throws EmulatorException;

	/**
	 * Estado de pagos habilitados de un afiliado
	 *
	 * @param codigo codigo del afiliado
	 * @return cuerpo con data y meta
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> estadoPagosAfiliado(String codigo) throws EmulatorException;

	/**
	 * Recibe una notificacion por correo. No envia el correo: imprime el contenido en consola.
	 *
	 * @param cuerpo JSON de la notificacion
	 * @return respuesta de exito
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> enviarCorreo(String cuerpo) throws EmulatorException;

	/**
	 * Solicita un codigo MFA. El codigo OTP se imprime en consola.
	 *
	 * @param cuerpo JSON con rut y producto
	 * @return respuesta con guid y expiracion
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public RespuestaExterna solicitarMfa(String cuerpo) throws EmulatorException;

	/**
	 * Valida un codigo MFA emitido por {@link #solicitarMfa(String)}
	 *
	 * @param cuerpo JSON con rut, guid y code
	 * @return respuesta de exito o de error MFA
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public RespuestaExterna validarMfa(String cuerpo) throws EmulatorException;

	/**
	 * Genera un token de busqueda de comercios
	 *
	 * @return mapa con exchangeToken y expiresIn
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> tokenBuscadorComercios() throws EmulatorException;

	/**
	 * Valida un OTP de softtoken (siempre valido en el emulador)
	 *
	 * @return cuerpo ValidateOtpResponse
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> validarOtpSofttoken() throws EmulatorException;

	/**
	 * Borra un dispositivo ILCAT en softtoken
	 *
	 * @return cuerpo DeleteDevice
	 * @throws EmulatorException si el servicio no puede completarse
	 */
	public Map<String, Object> borrarIlcatSofttoken() throws EmulatorException;

	/**
	 * Respuesta HTTP externa con estado y cuerpo explicitos
	 *
	 * @param estado codigo HTTP a devolver
	 * @param cuerpo contenido JSON a devolver
	 */
	public record RespuestaExterna(HttpStatus estado, Map<String, Object> cuerpo) {
	}
}
