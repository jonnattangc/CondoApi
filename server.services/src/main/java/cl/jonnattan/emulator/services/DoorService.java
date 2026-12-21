package cl.jonnattan.emulator.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jonnattan.emulator.Door;
import cl.jonnattan.emulator.daos.IDaoDoor;
import cl.jonnattan.emulator.dto.door.DoorRequestDTO;
import cl.jonnattan.emulator.dto.door.DoorResponseDTO;
import cl.jonnattan.emulator.interfaces.IDoors;
import cl.jonnattan.emulator.utils.EmulatorException;

/**
 * Servicio que atiende la apertura de puertas de la app m'ovil de
 * condominio
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0 del 06-07-2026
 *
 */
@Service
public class DoorService implements IDoors {

	private static final Logger logger = LoggerFactory.getLogger(DoorService.class);

	private final IDaoDoor doorRepository;
	private final MobileAuthService mobileAuthService;

	private final DeviceSignatureService deviceSignatureService;

	public DoorService(IDaoDoor doorRepository, MobileAuthService mobileAuthService,
			DeviceSignatureService deviceSignatureService) {
		this.doorRepository = doorRepository;
		this.mobileAuthService = mobileAuthService;
		this.deviceSignatureService = deviceSignatureService;
	}

	@Override
	@Transactional
	public DoorResponseDTO openDoor(DoorRequestDTO request, String authorization, SignedRequest signedRequest)
			throws EmulatorException {
		logger.info("Service para abrir puerta");
		mobileAuthService.validate(authorization);
		deviceSignatureService.verify(signedRequest);
		// El imei del cuerpo debe coincidir con el dispositivo que firmo
		if (request.getImei() == null || !request.getImei().equals(signedRequest.deviceHash())) {
			throw new EmulatorException("El dispositivo firmante no coincide con el imei", "401");
		}
		Door door = doorRepository.findByImeiAndDoorId(request.getImei(), request.getIddoor());
		if (door == null) {
			door = new Door();
			door.setImei(request.getImei());
			door.setDoorId(request.getIddoor());
		}
		door.setName(request.getName());
		door.setState(request.getState());
		doorRepository.save(door);

		DoorResponseDTO response = new DoorResponseDTO();
		response.setOpened(Boolean.TRUE);
		return response;
	}
}
