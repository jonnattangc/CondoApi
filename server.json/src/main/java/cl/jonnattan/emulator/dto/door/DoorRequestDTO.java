package cl.jonnattan.emulator.dto.door;

import lombok.Data;

@Data
public class DoorRequestDTO {
	private String imei;
	private Integer iddoor;
	private String name;
	private Boolean state;
}
