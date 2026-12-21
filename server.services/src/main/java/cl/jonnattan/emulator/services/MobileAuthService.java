package cl.jonnattan.emulator.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Servicio que valida el token compartido que env'ia la app m'ovil de
 * condominio en el header Authorization (esquema "Basic &lt;token&gt;" no
 * est'andar, no es Basic Auth HTTP real)
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0 del 06-07-2026
 *
 */
@Service
public class MobileAuthService {

	private final String mobileAuthKey;

	public MobileAuthService(@Value("${app.security.mobile-auth-key}") String mobileAuthKey) {
		this.mobileAuthKey = mobileAuthKey;
	}

	public void validate(String authorization) throws EmulatorException {
		String expected = "Basic " + mobileAuthKey;
		if (authorization == null || !authorization.equals(expected)) {
			throw new EmulatorException("Token de autorización inválido", "401");
		}
	}
}
