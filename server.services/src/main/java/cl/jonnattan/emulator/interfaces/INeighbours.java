package cl.jonnattan.emulator.interfaces;

import cl.jonnattan.emulator.dto.neighbour.NeighbourRequestDTO;
import cl.jonnattan.emulator.dto.neighbour.ValidateImeiResponseDTO;
import cl.jonnattan.emulator.utils.EmulatorException;

public interface INeighbours {

	public ValidateImeiResponseDTO validateImei(String imei, String authorization) throws EmulatorException;

	public Boolean saveNeighbour(NeighbourRequestDTO request) throws EmulatorException;
}
