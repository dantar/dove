package it.dantar.cav.entities;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CarrelloDao extends JpaRepository<Carrello, UUID> {

	@Query("select c from Carrello c, CarrelloUtente cu "
			+ "where cu.idCarrello = c.id and cu.idUtente = :idUtente "
			+ "order by lower(c.nome), c.id")
	List<Carrello> findByUtente(String idUtente);

}
