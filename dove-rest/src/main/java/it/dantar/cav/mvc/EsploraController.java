package it.dantar.cav.mvc;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.dantar.cav.entities.Oggetto;
import it.dantar.cav.entities.OggettoDao;
import it.dantar.cav.entities.Posto;
import it.dantar.cav.entities.PostoDao;
import lombok.Data;
import lombok.experimental.Accessors;

@RestController
public class EsploraController {

	@Autowired
	private PostoDao postoDao; 
	@Autowired
	private OggettoDao oggettoDao; 
	@Autowired
	private PicturesService picturesService;
	@Autowired
	private CarrelloService carrelloService;

	@GetMapping("/browse/root")
	public PostoBrowseDto browseRoot() {
		return new PostoBrowseDto(
				null,
				null,
				null, 
				null,
				postoDao.findRoot()
				);
	}

	@GetMapping("/browse/posto/{uuid}")
	public PostoBrowseDto browsePosto(@PathVariable("uuid") String uuid) {
		Optional<Posto> p = postoDao.findById(uuid);
		if (p.isEmpty()) {
			throw new RuntimeException();
		}
		Posto posto = p.get();
		return browsePosto(posto);
	}

	private PostoBrowseDto browsePosto(Posto posto) {
		List<Oggetto> oggetti = oggettoDao.findByIdPosto(posto.getId());
		carrelloService.annotaSelezioni(oggetti);
		return new PostoBrowseDto(
				posto.getRepo(),
				postoDao.findPostoBreadcrumbs(posto.getId()),
				posto, 
				oggetti,
				postoDao.findByPercorso(posto.ownPath()));
	}

	@PostMapping("/posto/{id}/sposta/{idDest}")
	@Transactional
	public PostoBrowseDto spostaPosto(@PathVariable String id, @PathVariable String idDest) {
		Posto posto = postoDao.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "posto non trovato"));
		Posto dest = postoDao.findById(idDest)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "destinazione non trovata"));
		if (posto.getPercorso() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "la radice dell'archivio non si sposta");
		}
		if (!posto.getRepo().equals(dest.getRepo())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "destinazione in un altro archivio");
		}
		String ownPath = posto.ownPath();
		if (dest.getId().equals(posto.getId())
				|| ownPath.equals(dest.getPercorso())
				|| (dest.getPercorso() != null && dest.getPercorso().startsWith(ownPath + "."))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "destinazione dentro il posto da spostare");
		}
		int oldLen = posto.getPercorso().split("\\.").length;
		postoDao.spostaSottoalbero(posto.getId(), ownPath, oldLen, dest.ownPath());
		return browsePosto(id);
	}

	@PostMapping("/browse/posto/{uuid}/add/{item}")
	public PostoBrowseDto browsePostoAddItem(@PathVariable("uuid") String uuid, @PathVariable("item") String item) {
		Posto posto = postoDao.findById(uuid).orElseThrow(IllegalArgumentException::new);
		Optional<Oggetto> found = oggettoDao.findById(item);
		Oggetto oggetto = found.orElse(
				new Oggetto()
				.setId(item)
				.setThumbnail("")
				);
		oggetto
		.setIdPosto(uuid)
		.setRepo(posto.getRepo())
		;
		oggettoDao.save(oggetto);
		return this.browsePosto(uuid);
	}

	@GetMapping("/browse/oggetto/{uuid}")
	public OggettoBrowseDto browseOggetto(@PathVariable("uuid") String uuid) {
		Optional<Oggetto> found = oggettoDao.findById(uuid);
		if (!found.isPresent()) {
			throw new RuntimeException();
		}
		return browseOggetto(found.get());
	}

	private OggettoBrowseDto browseOggetto(Oggetto oggetto) {
		this.picturesService.caricaImmagini(oggetto);
		carrelloService.annotaSelezioni(oggetto);
		Optional<Posto> postoOpt = postoDao.findById(oggetto.getIdPosto());
		return new OggettoBrowseDto(
				postoOpt.map(posto -> posto.getRepo()).orElse(null),
				postoDao.findPostoBreadcrumbs(oggetto.getIdPosto()),
				postoOpt.orElse(null), 
				oggetto);
	}
	
	@GetMapping("/any/{uuid}/browse")
	public AnyBrowseDto browseAny(@PathVariable("uuid") String uuid) {
		Optional<Oggetto> oggetto = oggettoDao.findById(uuid);
		if (oggetto.isPresent()) {
			OggettoBrowseDto bo = browseOggetto(oggetto.get());
			return new AnyBrowseDto()
					.setBreadcrumbs(bo.getBreadcrumbs())
					.setOggetto(bo.getOggetto())
					.setPosto(bo.getPosto())
					;
		}
		Optional<Posto> posto = postoDao.findById(uuid);
		if (posto.isPresent()) {
			PostoBrowseDto bo = browsePosto(posto.get());
			return new AnyBrowseDto()
					.setBreadcrumbs(bo.getBreadcrumbs())
					.setPosto(bo.getPosto())
					.setPosti(bo.getPosti())
					.setOggetti(bo.getOggetti())
					;
		}
		throw new RuntimeException();
	}

	@Data
	@Accessors(chain = true)
	public static class AnyDto {
		String id;
		String tipo;
		Oggetto oggetto;
		Posto posto;
	}
	
	@GetMapping("/any/{uuid}")
	public AnyDto fetchAnyObj(@PathVariable("uuid") String uuid) {
		Optional<Oggetto> oggetto = oggettoDao.findById(uuid);
		if (oggetto.isPresent()) {
			return new AnyDto()
					.setId(uuid)
					.setTipo("oggetto")
					.setOggetto(oggetto.get())
					;
		}
		Optional<Posto> posto = postoDao.findById(uuid);
		if (posto.isPresent()) {
			return new AnyDto()
					.setId(uuid)
					.setTipo("posto")
					.setPosto(posto.get())
					;
		}
		return new AnyDto()
				.setId(uuid);
	}

}
