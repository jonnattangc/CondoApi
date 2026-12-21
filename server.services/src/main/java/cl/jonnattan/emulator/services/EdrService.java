package cl.jonnattan.emulator.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.jonnattan.emulator.User;
import cl.jonnattan.emulator.daos.IDaoUser;
import cl.jonnattan.emulator.interfaces.IEdr;
import cl.jonnattan.emulator.interfaces.IUtilities;
import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Servicio de autenticacion EDR emulada (tickets SWT de TRT y TRJ).
 *
 * Responde siempre de forma local: no realiza llamadas a servicios reales.
 */
@Service
public class EdrService implements IEdr {

	private static final Logger logger = LoggerFactory.getLogger(EdrService.class);

	/** Realm usado cuando la solicitud no informa uno */
	private static final String REALM_DEFECTO = "EMULATOR";

	private final ObjectMapper objectMapper;
	private final IDaoUser userRepository;
	private final IUtilities util;

	public EdrService(ObjectMapper objectMapper, IDaoUser userRepository, IUtilities util) {
		this.objectMapper = objectMapper;
		this.userRepository = userRepository;
		this.util = util;
	}

	/**
	 * Autentica un usuario emulado y genera el ticket SWT correspondiente.
	 *
	 * @param headerRx cabeceras o parametros del login (wrap_name, wrap_password, realm)
	 * @return cadena con wrap_access_token y su expiracion
	 * @throws EmulatorException si faltan credenciales o el usuario no puede persistirse
	 */
	@Transactional
	@Override
	public String loginEdr(MultiValueMap<String, String> headerRx) throws EmulatorException {
		logger.info("Service de login EDR emulado");
		try {
			String header = objectMapper.writeValueAsString(headerRx);
			String name = primerValor(headerRx, "wrap_name");
			String pass = primerValor(headerRx, "wrap_password");
			String realm = primerValor(headerRx, "realm");
			if (realm == null) {
				realm = REALM_DEFECTO;
			}
			if (name == null || pass == null) {
				throw new EmulatorException("Faltan credenciales de login", "1222");
			}
			String accesstoken = util.SHA256(header);
			logger.info("name: {} realm: {}", name, realm);

			User user = userRepository.findByNameUserAndPassword(name, pass);
			if (user != null) {
				user.setAccessToken(accesstoken);
				userRepository.save(user);
				logger.info("#### User Id: {}", user.getId());
			} else {
				// rut y mail son obligatorios y unicos: se derivan del nombre de usuario
				user = userRepository.findByRut(name);
				if (user == null) {
					user = new User();
					user.setRut(name);
					user.setMail(name + "@emulador.local");
					user.setType(cl.jonnattan.emulator.enums.EUserType.NORMAL);
				}
				user.setNameUser(name);
				user.setPassword(pass);
				user.setRealm(realm);
				user.setAccessToken(accesstoken);
				logger.info("Se guarda...: {}", name);
				userRepository.save(user);
			}

			long expiraEpoch = (System.currentTimeMillis() + (24L * 3600L * 1000L)) / 1000L;
			return String.format("wrap_access_token=%s&wrap_access_token_expires_in=%d", accesstoken, expiraEpoch);
		} catch (EmulatorException e) {
			throw e;
		} catch (Exception e) {
			logger.error("Error en login EDR", e);
			throw new EmulatorException("No se puede logear user", "1223");
		}
	}

	/**
	 * Obtiene el primer valor de una clave del mapa de parametros.
	 *
	 * @param mapa parametros o cabeceras recibidas
	 * @param clave nombre del parametro a buscar
	 * @return primer valor de la clave o null si no existe
	 */
	private String primerValor(MultiValueMap<String, String> mapa, String clave) {
		java.util.List<String> valores = mapa.get(clave);
		return valores == null || valores.isEmpty() ? null : valores.get(0);
	}
}
