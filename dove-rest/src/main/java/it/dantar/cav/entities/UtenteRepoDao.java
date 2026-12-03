package it.dantar.cav.entities;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UtenteRepoDao extends JpaRepository<UtenteRepo, String> {

	@Query("select p, rs "
			+ "from Utente u, UtenteRepo ur, Posto p, RepoSchemi rs "
			+ "where rs.id = ur.idRepo "
			+ "and p.id = ur.idRepo "
			+ "and ur.idUtente = u.id "
			+ "and u.username = :username ")
	List<Object[]> findByUsername(String username);

	/** users with access to the repo that are not yet members of the cart */
	@Query("select u from Utente u, UtenteRepo ur "
			+ "where ur.idUtente = u.id "
			+ "and ur.idRepo = :idRepo "
			+ "and not exists (select cu from CarrelloUtente cu where cu.idCarrello = :idCarrello and cu.idUtente = u.id) "
			+ "order by lower(u.username)")
	List<Utente> candidatiCarrello(String idRepo, UUID idCarrello);

	boolean existsByIdUtenteAndIdRepo(String idUtente, String idRepo);

}
