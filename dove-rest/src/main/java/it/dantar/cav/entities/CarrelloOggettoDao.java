package it.dantar.cav.entities;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CarrelloOggettoDao extends JpaRepository<CarrelloOggetto, CarrelloOggetto.Pk> {

	@Query("select co.idCarrello, count(co) from CarrelloOggetto co where co.idCarrello in :ids group by co.idCarrello")
	List<Object[]> countByCarrelli(Collection<UUID> ids);

	/** (idOggetto, idCarrello) pairs of the items selected in the user's active carts */
	@Query("select co.idOggetto, co.idCarrello from CarrelloOggetto co, CarrelloUtente cu "
			+ "where cu.idCarrello = co.idCarrello "
			+ "and cu.idUtente = :idUtente "
			+ "and cu.stato = '" + CarrelloUtente.ATTIVO + "' "
			+ "and co.idOggetto in :idsOggetto")
	List<Object[]> selezioni(String idUtente, Collection<String> idsOggetto);

}
