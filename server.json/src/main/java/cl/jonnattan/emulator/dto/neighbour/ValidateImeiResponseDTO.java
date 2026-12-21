package cl.jonnattan.emulator.dto.neighbour;

import cl.jonnattan.emulator.dto.ints.IEmulator;
import lombok.Data;

@Data
public class ValidateImeiResponseDTO implements IEmulator {
	private String nombre;
	private String depto;
	private String torre;
}
