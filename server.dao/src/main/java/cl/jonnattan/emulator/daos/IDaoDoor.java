package cl.jonnattan.emulator.daos;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import cl.jonnattan.emulator.Door;

@Repository
public interface IDaoDoor extends CrudRepository<Door, Long> {

	public Door findByImeiAndDoorId(final String imei, final Integer doorId);
}
