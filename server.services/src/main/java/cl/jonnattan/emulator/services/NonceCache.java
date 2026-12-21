package cl.jonnattan.emulator.services;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache en memoria, acotada y con TTL, de nonces ya usados.
 */
public class NonceCache {

	private final ConcurrentHashMap<String, Long> entries = new ConcurrentHashMap<>();
	private final long ttlMillis;
	private final int maxSize;
	private final Clock clock;

	/**
	 * @param ttlMillis tiempo de vida de cada nonce
	 * @param maxSize   maximo de nonces retenidos
	 * @param clock     reloj (inyectable para pruebas)
	 */
	public NonceCache(long ttlMillis, int maxSize, Clock clock) {
		this.ttlMillis = ttlMillis;
		this.maxSize = maxSize;
		this.clock = clock;
	}

	/**
	 * Registra el nonce si no existe o ya expiro.
	 *
	 * @param key clave unica (dispositivo + nonce)
	 * @return true si se registro; false si es repetido o la cache esta llena
	 */
	public boolean register(String key) {
		long now = clock.millis();
		if (entries.size() >= maxSize) {
			entries.values().removeIf(expiry -> expiry <= now);
			if (entries.size() >= maxSize) {
				return false;
			}
		}
		long expiry = now + ttlMillis;
		boolean[] added = { false };
		entries.compute(key, (k, old) -> {
			if (old == null || old <= now) {
				added[0] = true;
				return expiry;
			}
			return old;
		});
		return added[0];
	}
}
