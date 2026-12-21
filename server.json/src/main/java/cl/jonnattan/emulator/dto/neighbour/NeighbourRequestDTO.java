package cl.jonnattan.emulator.dto.neighbour;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class NeighbourRequestDTO {
	/** Hash del dispositivo (SHA-256 hex minuscula de 64 caracteres) */
	private String imei;
	private String name;
	private String mail;
	private String depto;
	private String torre;
	private Boolean pet;
	/** Ciphertext ML-KEM-768 RAW (1088 bytes) en Base64 estandar */
	@JsonProperty("kem_ct")
	private String kemCt;
	/** Identificador de la llave publica del servidor usada para encapsular */
	@JsonProperty("key_id")
	private String keyId;
}
