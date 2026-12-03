package it.dantar.cav.entities;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface OggettoDao extends JpaRepository<Oggetto, String>, JpaSpecificationExecutor<Oggetto> {

	List<Oggetto> findByIdPosto(String idPosto);

	@Modifying
	@Query("update Oggetto o set o.id = :prefix || ':' || o.id where o.id = :idOggetto")
	void dropOggetto(String idOggetto, String prefix);

	@Query("select o from Oggetto o where o.idPosto != :idPosto and o.repo = :repo and o.id in :codes")
	List<Oggetto> findAllByRepoNotInPosto(String idPosto, String repo, List<String> codes);

	@Query("select o.idPosto, count(o) from Oggetto o where o.idPosto in :ids group by o.idPosto")
	List<Object[]> countByPosti(Collection<String> ids);

	/** rows of (Oggetto, Utente who selected it, CarrelloOggetto) for the items in a cart */
	@Query("select o, u, co from CarrelloOggetto co "
			+ "join Oggetto o on o.id = co.idOggetto "
			+ "left join Utente u on u.id = co.idUtente "
			+ "where co.idCarrello = :idCarrello "
			+ "order by co.registrato, o.id")
	List<Object[]> findByCarrello(UUID idCarrello);

	@Modifying
	@Query("update Oggetto o set o.idPosto = :idPosto "
			+ "where o.id in (select co.idOggetto from CarrelloOggetto co where co.idCarrello = :idCarrello)")
	int spostaCarrello(UUID idCarrello, String idPosto);

}
