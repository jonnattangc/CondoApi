package cl.jonnattan.emulator.services;

import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jonnattan.emulator.Neighbour;
import cl.jonnattan.emulator.daos.IDaoNeighbour;
import cl.jonnattan.emulator.dto.neighbour.NeighbourRequestDTO;
import cl.jonnattan.emulator.dto.neighbour.ValidateImeiResponseDTO;
import cl.jonnattan.emulator.interfaces.INeighbours;
import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Servicio que atiende el registro y la validaci'on de vecinos de la
 * app m'ovil de condominio
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0 del 06-07-2026
 *
 */
@Service
public class NeighbourService implements INeighbours {

	private static final Logger logger = LoggerFactory.getLogger(NeighbourService.class);

	private static final Pattern DEVICE_HASH_PATTERN = Pattern.compile("^[0-9a-f]{64}$");

	private final IDaoNeighbour neighbourRepository;
	private final MobileAuthService mobileAuthService;
	private final PqcKemService pqcKemService;

	public NeighbourService(IDaoNeighbour neighbourRepository, MobileAuthService mobileAuthService,
			PqcKemService pqcKemService) {
		this.neighbourRepository = neighbourRepository;
		this.mobileAuthService = mobileAuthService;
		this.pqcKemService = pqcKemService;
	}

	@Override
	@Transactional(readOnly = true)
	public ValidateImeiResponseDTO validateImei(String imei, String authorization) throws EmulatorException {
		logger.info("Service para validar IMEI");
		mobileAuthService.validate(authorization);
		Neighbour neighbour = neighbourRepository.findByImei(imei);
		if (neighbour == null) {
			throw new EmulatorException("IMEI no encontrado", "404");
		}
		ValidateImeiResponseDTO response = new ValidateImeiResponseDTO();
		response.setNombre(neighbour.getName());
		response.setDepto(neighbour.getDepto());
		response.setTorre(neighbour.getTorre());
		return response;
	}

	@Override
	@Transactional
	public Boolean saveNeighbour(NeighbourRequestDTO request) throws EmulatorException {
		logger.info("Service para guardar vecino");
		if (request.getImei() == null || !DEVICE_HASH_PATTERN.matcher(request.getImei()).matches()) {
			throw new EmulatorException("imei debe ser un hash SHA-256 hex en minuscula", "400");
		}
		// Decaps primero: si kem_ct o key_id son invalidos no se persiste nada
		byte[] kemSecret = pqcKemService.decapsulate(request.getKemCt(), request.getKeyId());
		Neighbour neighbour = neighbourRepository.findByImei(request.getImei());
		if (neighbour == null) {
			neighbour = new Neighbour();
		}
		neighbour.setKemSecret(pqcKemService.encryptAtRest(kemSecret));
		neighbour.setKemKeyId(request.getKeyId());
		neighbour.setImei(request.getImei());
		neighbour.setName(request.getName());
		neighbour.setMail(request.getMail());
		neighbour.setDepto(request.getDepto());
		neighbour.setTorre(request.getTorre());
		neighbour.setHasPet(request.getPet());
		neighbourRepository.save(neighbour);
		return Boolean.TRUE;
	}
}
