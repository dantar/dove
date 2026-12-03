package it.dantar.cav.entities;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CarrelloUtenteDao extends JpaRepository<CarrelloUtente, CarrelloUtente.Pk> {

	Optional<CarrelloUtente> findByIdCarrelloAndIdUtente(UUID idCarrello, String idUtente);

	long countByIdCarrello(UUID idCarrello);

	/** rows of (CarrelloUtente, Utente) for the given carts */
	@Query("select cu, u from CarrelloUtente cu, Utente u "
			+ "where u.id = cu.idUtente and cu.idCarrello in :ids "
			+ "order by lower(u.username)")
	List<Object[]> findMembri(Collection<UUID> ids);

}
