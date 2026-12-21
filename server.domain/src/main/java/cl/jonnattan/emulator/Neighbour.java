package cl.jonnattan.emulator;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Data;

/**
 * Clase tupla de la base de datos para vecinos de la app m'ovil de condominio
 *
 * @author Jonnattan Griffiths
 * @since EMULADOR
 * @version 1.0 del 06-07-2026
 *
 */
@Entity
@Table(name = "neighbour")
@Data
public class Neighbour {
	@Id
	@Column(name = "id_neighbour", nullable = false, unique = true)
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "imei", nullable = false)
	private String imei;

	/** Secreto compartido ML-KEM cifrado en reposo (AES-256-GCM, Base64) */
	@Column(name = "kem_secret", length = 512)
	private String kemSecret;

	/** Identificador de la llave ML-KEM del servidor usada en el registro */
	@Column(name = "kem_key_id", length = 32)
	private String kemKeyId;

	@Column(name = "name")
	private String name;

	@Column(name = "mail")
	private String mail;

	@Column(name = "depto")
	private String depto;

	@Column(name = "torre")
	private String torre;

	@Column(name = "has_pet")
	private Boolean hasPet;

	@Column(name = "updated_at")
	@Temporal(TemporalType.TIMESTAMP)
	@DateTimeFormat(pattern = "dd-MM-yyyy'T'HH:mm:ss")
	private Date updatedAt;

	@Column(name = "created_at")
	@Temporal(TemporalType.TIMESTAMP)
	@DateTimeFormat(pattern = "dd-MM-yyyy'T'HH:mm:ss")
	private Date createdAt;

	@PrePersist
	public void prePersist() {
		createdAt = new Date();
		updatedAt = new Date();
	}

	@PreUpdate
	public void preUpdate() {
		updatedAt = new Date();
	}
}
