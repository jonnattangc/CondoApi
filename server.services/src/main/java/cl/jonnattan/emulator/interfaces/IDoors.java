package cl.jonnattan.emulator.interfaces;

import cl.jonnattan.emulator.dto.door.DoorRequestDTO;
import cl.jonnattan.emulator.dto.door.DoorResponseDTO;
import cl.jonnattan.emulator.services.SignedRequest;
import cl.jonnattan.emulator.utils.EmulatorException;

public interface IDoors {

	public DoorResponseDTO openDoor(DoorRequestDTO request, String authorization, SignedRequest signedRequest) throws EmulatorException;
}
