package it.dantar.cav.mvc;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.dantar.cav.entities.Checkout;
import it.dantar.cav.entities.CheckoutDao;
import it.dantar.cav.entities.Oggetto;
import it.dantar.cav.entities.OggettoDao;
import it.dantar.cav.entities.Posto;
import it.dantar.cav.entities.PostoDao;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class IngressoController {

	private final PostoDao postoDao; 
	private final OggettoDao oggettoDao; 
	private final PicturesService pictureService;
	private final CheckoutDao checkoutDao;
	private final ObjectMapper mapper;
	private final CarrelloService carrelloService;
		
	@GetMapping("/posto/{uuid}")
	public Posto getPosto(@PathVariable("uuid") String uuid) {
		return postoDao.findById(uuid).get();
	}

	@GetMapping("/posto")
	public List<Posto> getPostoAll() {
		return postoDao.findAll();
	}

	@GetMapping("/repo/{uuid}/tree")
	public PostoTreeNodeDto getRepoTree(@PathVariable("uuid") String uuid) {
		Posto root = postoDao.findById(uuid).orElseThrow(IllegalArgumentException::new);
		if (root.getPercorso() != null) {
			throw new IllegalArgumentException(String.format("%s is not a repository root", uuid));
		}
		List<Posto> posti = postoDao.findRepoTree(root.getId(), root.getPathId());
		Map<String, PostoTreeNodeDto> byPathId = new HashMap<>();
		Map<String, PostoTreeNodeDto> byId = new HashMap<>();
		for (Posto posto : posti) {
			PostoTreeNodeDto node = new PostoTreeNodeDto().setRepo(root.getId()).setPosto(posto);
			byPathId.put(posto.getPathId(), node);
			byId.put(posto.getId(), node);
		}
		for (Posto posto : posti) {
			if (posto.getPercorso() == null) {
				continue;
			}
			String[] labels = posto.getPercorso().split("\\.");
			PostoTreeNodeDto parent = byPathId.get(labels[labels.length - 1]);
			if (parent != null) {
				parent.getPosti().add(byId.get(posto.getId()));
			}
		}
		if (!byId.isEmpty()) {
			for (Object[] row : oggettoDao.countByPosti(byId.keySet())) {
				PostoTreeNodeDto node = byId.get((String) row[0]);
				if (node != null) {
					node.setNumeroOggetti(((Number) row[1]).longValue());
				}
			}
		}
		PostoTreeNodeDto rootNode = byId.get(root.getId());
		sortTree(rootNode);
		return rootNode;
	}

	private static final Comparator<PostoTreeNodeDto> TREE_ORDER = Comparator
			.comparing((PostoTreeNodeDto n) -> displayName(n.getPosto()), String.CASE_INSENSITIVE_ORDER)
			.thenComparing(n -> n.getPosto().getId());

	private static String displayName(Posto posto) {
		return posto.getNome() == null || posto.getNome().isBlank() ? posto.getId() : posto.getNome();
	}

	private void sortTree(PostoTreeNodeDto node) {
		node.getPosti().sort(TREE_ORDER);
		node.getPosti().forEach(this::sortTree);
	}

	@PostMapping("/posto")
	public Posto nuovoPosto(@RequestBody Posto posto) {
		if (posto.getId() == null) {			
			posto.setId(UUID.randomUUID().toString());
		}
		postoDao.save(posto);
		return posto;
	}

	@PostMapping("/posto/{main}/{branch}")
	public Posto nuovoBranch(@PathVariable String main, @PathVariable String branch) {
		Posto posto = createPosto(branch);
		Posto mainPosto = postoDao.findById(main).orElseThrow(IllegalArgumentException::new);
		posto.setPercorso(mainPosto.getPercorso() == null ? mainPosto.getPathId() : String.format("%s.%s", mainPosto.getPercorso(), mainPosto.getPathId()));
		postoDao.save(posto);
		return posto;
	}

	@PostMapping("/posto/{main}/codes")
	public List<Oggetto> addCodes(@PathVariable String main, @RequestBody List<String> codes) {
		Posto posto = postoDao.findById(main).orElseThrow(IllegalArgumentException::new);
		List<String> idEsistenti = new ArrayList<>();
		postoDao.findAllById(codes).forEach(p -> idEsistenti.add(p.getId()));
		List<Oggetto> oggettiEsistenti = oggettoDao
				.findAllByRepoNotInPosto(main, posto.getRepo(), codes)
				.stream()
				.map(oggetto -> oggetto.setIdPosto(main))
				.peek(oggetto -> idEsistenti.add(oggetto.getId()))
				.toList()
				;
		oggettoDao.saveAll(oggettiEsistenti);
		List<Oggetto> oggettiNuovi = codes
				.stream()
				.filter(code -> !idEsistenti.contains(code))
				.map(uuid -> new Oggetto()
						.setId(uuid)
						.setIdPosto(posto.getId())
						.setRepo(posto.getRepo())
						.setThumbnail("")
						.setScheda(mapper.createObjectNode())
						.setNome("")
						)
				.toList();
		oggettoDao.saveAll(oggettiNuovi);
		List<Oggetto> result = new ArrayList<>();
		result.addAll(oggettiEsistenti);
		result.addAll(oggettiNuovi);
		carrelloService.annotaSelezioni(result);
		return result;
	}

	@PostMapping("/posto/{branch}")
	public Posto nuovoRoot(@PathVariable String branch) {
		Posto posto = createPosto(branch);
		postoDao.save(posto);
		return posto;
	}

	private Posto createPosto(String uuid) {
		Posto posto = new Posto();
		posto.setId(uuid);
		posto.setNome("");
		posto.setThumbnail("");
		return posto;
	}

	@GetMapping("/oggetto/{uuid}")
	public Oggetto getOggetto(@PathVariable("uuid") String uuid) {
		Optional<Oggetto> found = oggettoDao.findById(uuid);
		if (found.isPresent()) {
			this.pictureService.caricaImmagini(found.get());
			carrelloService.annotaSelezioni(found.get());
		}
		return found.get();
	}

	@DeleteMapping("/oggetto/{uuid}")
	public boolean deleteOggetto(@PathVariable("uuid") String uuid) {
		Optional<Oggetto> found = oggettoDao.findById(uuid);
		if (found.isPresent()) {
			return doDeleteOggetto(found.get());
		}
		return false;
	}

	private boolean doDeleteOggetto(Oggetto oggetto) {
		this.pictureService.deleteAllPicturesAndDir(oggetto.getId());
		oggettoDao.delete(oggetto);
		return true;
	}

	@GetMapping("/oggetto")
	public List<Oggetto> getOggettoAll() {
		return oggettoDao.findAll();
	}

	@PostMapping("/oggetto")
	public Oggetto nuovoOggetto(@RequestBody Oggetto oggetto) {
		oggetto.setId(Optional.ofNullable(oggetto.getId()).orElse(UUID.randomUUID().toString()));
		oggetto.setThumbnail(Optional.ofNullable(oggetto.getThumbnail()).orElse(""));
		oggettoDao.save(oggetto);
		return oggetto;
	}

	@PostMapping("/gallery/{uuid}")
	public List<String> uploadPictures(@PathVariable String uuid, @RequestBody List<String> pictures) throws IOException {
		for (String picture: pictures) {
			this.pictureService.savePicture(uuid, picture);
		}
		Optional<Oggetto> found = oggettoDao.findById(uuid);
		List<String> all = this.pictureService.allPictureUuids(uuid);
		if (found.isPresent() && !all.isEmpty()) {
			Oggetto oggetto = found.get();
			if (!all.get(0).equals(oggetto.getThumbnail())) {
				oggetto.setThumbnail(all.get(0));
				oggettoDao.save(oggetto);
			}
		}
		return all;
	}

	@PostMapping("/oggetto/{uuid}/picture")
	public List<String> postPicture(@PathVariable String uuid, @RequestBody String picture) throws IOException {
		Optional<Oggetto> found = oggettoDao.findById(uuid);
		if (found.isPresent()) {
			Oggetto oggetto = found.get();
			this.pictureService.caricaImmagini(oggetto);
			String pictureId = this.pictureService.savePicture(uuid, picture);
			if (oggetto.getImmagini().isEmpty() || oggetto.getThumbnail() == null) {
				oggetto.setThumbnail(pictureId);
				oggettoDao.save(oggetto);
			}
		}
		return this.pictureService.allPictureUuids(uuid);
	}

	@DeleteMapping("/picture/{uuid}/{code}")
	public Boolean deletePicture(@PathVariable("uuid") String uuid, @PathVariable("code") String code) throws IOException {
		return this.pictureService.deletePicture(uuid, code);
	}

	@PostMapping("/oggetto/{idOggetto}/drop/{prefix}")
	@Transactional
	public Oggetto dropOggetto(@PathVariable String idOggetto, @PathVariable String prefix) {
		oggettoDao.dropOggetto(idOggetto, prefix);
		return oggettoDao.findById(String.format("%s:%s", prefix, idOggetto)).orElseThrow(IllegalArgumentException::new);
	}

	@PostMapping("/oggetto/{uuid}/checkout")
	public Checkout checkoutOggetto(@PathVariable String uuid, @RequestBody JsonNode scheda) throws IOException {
		Oggetto oggetto = oggettoDao.findById(uuid).orElseThrow(IllegalArgumentException::new);
		Checkout checkout = new Checkout();
		checkout.setId(UUID.randomUUID().toString());
		checkout.setRepo(oggetto.getRepo());
		checkout.setScheda(scheda);
		checkout.setOggetto(mapper.valueToTree(oggetto));
		checkoutDao.save(checkout);
		this.doDeleteOggetto(oggetto);
		return checkout;
	}


}
