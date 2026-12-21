package cl.jonnattan.emulator.daos;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import cl.jonnattan.emulator.Neighbour;

@Repository
public interface IDaoNeighbour extends CrudRepository<Neighbour, Long> {

	public Neighbour findByImei(final String imei);
}
