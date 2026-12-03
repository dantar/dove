package it.dantar.cav.entities;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PostoDao extends JpaRepository<Posto, String> {

	@Query("select p from Posto p where p.percorso is null")
	List<Posto> findRoot();
	
	List<Posto> findByPercorso(String format);
	
	@Query("select p from Posto p, Breadcrumbs b where p.id = b.idBreadcrumb and b.idPosto = :uuid order by b.sort")
	List<Posto> findPostoBreadcrumbs(String uuid);

	@Query(value = "select * from posto p where p.id = :repo or p.percorso <@ cast(:pathId as ltree)", nativeQuery = true)
	List<Posto> findRepoTree(String repo, String pathId);

	/**
	 * Sposta il posto {@code id} (e tutto il suo sottoalbero) sotto il percorso {@code newBase}.
	 * {@code ownPath} è il percorso completo del posto spostato, {@code oldLen} il numero di livelli
	 * del suo percorso attuale (quello del genitore).
	 */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = "update posto set percorso = case when id = :id "
			+ "then cast(:newBase as ltree) "
			+ "else cast(:newBase as ltree) || subpath(percorso, :oldLen) end "
			+ "where id = :id or percorso <@ cast(:ownPath as ltree)", nativeQuery = true)
	int spostaSottoalbero(String id, String ownPath, int oldLen, String newBase);

}
