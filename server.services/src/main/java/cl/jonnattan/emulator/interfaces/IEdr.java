package cl.jonnattan.emulator.interfaces;

import org.springframework.util.MultiValueMap;

import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Contrato del servicio de autenticacion EDR emulada
 */
public interface IEdr {

	/**
	 * Autentica la solicitud y devuelve el ticket SWT
	 *
	 * @param headerRx cabeceras o parametros del login
	 * @return ticket generado
	 * @throws EmulatorException si el login no puede completarse
	 */
	public String loginEdr(MultiValueMap<String, String> headerRx) throws EmulatorException;
}
