package cl.jonnattan.emulator.dto.door;

import cl.jonnattan.emulator.dto.ints.IEmulator;
import lombok.Data;

@Data
public class DoorResponseDTO implements IEmulator {
	private Boolean opened;
}
