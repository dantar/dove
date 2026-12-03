package it.dantar.cav.mvc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.dantar.cav.entities.Carrello;
import it.dantar.cav.entities.CarrelloDao;
import it.dantar.cav.entities.CarrelloOggetto;
import it.dantar.cav.entities.CarrelloOggettoDao;
import it.dantar.cav.entities.CarrelloUtente;
import it.dantar.cav.entities.CarrelloUtenteDao;
import it.dantar.cav.entities.Oggetto;
import it.dantar.cav.entities.OggettoDao;
import it.dantar.cav.entities.Posto;
import it.dantar.cav.entities.PostoDao;
import it.dantar.cav.entities.Utente;
import it.dantar.cav.entities.UtenteRepoDao;
import it.dantar.cav.security.AppUserDetails;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CarrelloService {

	private final CarrelloDao carrelloDao;
	private final CarrelloUtenteDao carrelloUtenteDao;
	private final CarrelloOggettoDao carrelloOggettoDao;
	private final OggettoDao oggettoDao;
	private final PostoDao postoDao;
	private final UtenteRepoDao utenteRepoDao;

	public String utenteCorrente() {
		return AppUserDetails.loggedUser().getUtente().getId();
	}

	/** Fills Oggetto.carrelli with the logged user's active carts containing each item. */
	public void annotaSelezioni(Collection<Oggetto> oggetti) {
		if (oggetti == null || oggetti.isEmpty()) {
			return;
		}
		Map<String, List<Oggetto>> byId = new HashMap<>();
		for (Oggetto oggetto : oggetti) {
			oggetto.setCarrelli(new ArrayList<>());
			byId.computeIfAbsent(oggetto.getId(), k -> new ArrayList<>()).add(oggetto);
		}
		for (Object[] row : carrelloOggettoDao.selezioni(utenteCorrente(), byId.keySet())) {
			String idCarrello = row[1].toString();
			for (Oggetto oggetto : byId.getOrDefault((String) row[0], List.of())) {
				oggetto.getCarrelli().add(idCarrello);
			}
		}
	}

	public void annotaSelezioni(Oggetto oggetto) {
		if (oggetto != null) {
			annotaSelezioni(List.of(oggetto));
		}
	}

	// --- read

	@Transactional(readOnly = true)
	public List<CarrelloDto> carrelliUtente() {
		return toDtos(carrelloDao.findByUtente(utenteCorrente()));
	}

	@Transactional(readOnly = true)
	public CarrelloDto carrelloDto(UUID id) {
		verificaMembro(id);
		return toDtos(List.of(carrello(id))).get(0);
	}

	@Transactional(readOnly = true)
	public CarrelloBrowseDto browse(UUID id) {
		verificaMembro(id);
		CarrelloDto dto = toDtos(List.of(carrello(id))).get(0);
		List<CarrelloOggettoDto> oggetti = new ArrayList<>();
		for (Object[] row : oggettoDao.findByCarrello(id)) {
			oggetti.add(new CarrelloOggettoDto(
					(Oggetto) row[0],
					UtenteShortDto.of((Utente) row[1]),
					((CarrelloOggetto) row[2]).getRegistrato()));
		}
		annotaSelezioni(oggetti.stream().map(CarrelloOggettoDto::getOggetto).toList());
		return new CarrelloBrowseDto(dto, oggetti);
	}

	@Transactional(readOnly = true)
	public List<UtenteShortDto> candidati(UUID id) {
		verificaMembro(id);
		Carrello carrello = carrello(id);
		return utenteRepoDao.candidatiCarrello(carrello.getRepo(), id)
				.stream()
				.map(UtenteShortDto::of)
				.toList();
	}

	// --- write

	@Transactional
	public UUID crea(CarrelloForm form) {
		String me = utenteCorrente();
		if (form.getRepo() == null || !utenteRepoDao.existsByIdUtenteAndIdRepo(me, form.getRepo())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "repo non accessibile");
		}
		Carrello carrello = new Carrello()
				.setId(UUID.randomUUID())
				.setRepo(form.getRepo())
				.setNome(nomeValido(form.getNome()))
				.setDescrizione(descrizioneValida(form.getDescrizione()));
		carrelloDao.save(carrello);
		carrelloUtenteDao.save(new CarrelloUtente()
				.setIdCarrello(carrello.getId())
				.setIdUtente(me)
				.setStato(CarrelloUtente.ATTIVO));
		return carrello.getId();
	}

	@Transactional
	public void aggiorna(UUID id, CarrelloForm form) {
		verificaMembro(id);
		Carrello carrello = carrello(id);
		carrello
		.setNome(nomeValido(form.getNome()))
		.setDescrizione(descrizioneValida(form.getDescrizione()));
		carrelloDao.save(carrello);
	}

	@Transactional
	public void setStato(UUID id, String stato) {
		if (!CarrelloUtente.ATTIVO.equals(stato) && !CarrelloUtente.INATTIVO.equals(stato)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "stato non valido");
		}
		CarrelloUtente cu = verificaMembro(id);
		cu.setStato(stato);
		carrelloUtenteDao.save(cu);
	}

	/** The logged user leaves the cart; the cart is deleted when its last member leaves. */
	@Transactional
	public void esci(UUID id) {
		CarrelloUtente cu = verificaMembro(id);
		carrelloUtenteDao.delete(cu);
		carrelloUtenteDao.flush();
		if (carrelloUtenteDao.countByIdCarrello(id) == 0) {
			carrelloDao.deleteById(id);
		}
	}

	@Transactional
	public void aggiungiUtente(UUID id, String idUtente) {
		verificaMembro(id);
		Carrello carrello = carrello(id);
		boolean candidato = utenteRepoDao.candidatiCarrello(carrello.getRepo(), id)
				.stream()
				.anyMatch(u -> u.getId().equals(idUtente));
		if (!candidato) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "utente non aggiungibile");
		}
		carrelloUtenteDao.save(new CarrelloUtente()
				.setIdCarrello(id)
				.setIdUtente(idUtente)
				.setStato(CarrelloUtente.INATTIVO));
	}

	@Transactional
	public void seleziona(UUID id, String idOggetto) {
		verificaMembro(id);
		Carrello carrello = carrello(id);
		Oggetto oggetto = oggettoDao.findById(idOggetto)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "oggetto non trovato"));
		if (!carrello.getRepo().equals(oggetto.getRepo())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "oggetto di un altro archivio");
		}
		CarrelloOggetto.Pk pk = new CarrelloOggetto.Pk(id, idOggetto);
		if (!carrelloOggettoDao.existsById(pk)) {
			carrelloOggettoDao.save(new CarrelloOggetto()
					.setIdCarrello(id)
					.setIdOggetto(idOggetto)
					.setIdUtente(utenteCorrente()));
		}
	}

	@Transactional
	public void deseleziona(UUID id, String idOggetto) {
		verificaMembro(id);
		carrelloOggettoDao.findById(new CarrelloOggetto.Pk(id, idOggetto))
		.ifPresent(carrelloOggettoDao::delete);
	}

	/** Moves every selected item of the cart to the Posto; the items stay selected. */
	@Transactional
	public int sposta(UUID id, String idPosto) {
		verificaMembro(id);
		Carrello carrello = carrello(id);
		Posto posto = postoDao.findById(idPosto)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "posto non trovato"));
		if (!carrello.getRepo().equals(posto.getRepo())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "posto di un altro archivio");
		}
		return oggettoDao.spostaCarrello(id, idPosto);
	}

	// --- helpers

	private CarrelloUtente verificaMembro(UUID id) {
		return carrelloUtenteDao.findByIdCarrelloAndIdUtente(id, utenteCorrente())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "carrello non trovato"));
	}

	private Carrello carrello(UUID id) {
		return carrelloDao.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "carrello non trovato"));
	}

	private static String nomeValido(String nome) {
		if (nome == null || nome.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "nome obbligatorio");
		}
		return nome.trim();
	}

	private static String descrizioneValida(String descrizione) {
		return descrizione == null || descrizione.isBlank() ? null : descrizione.trim();
	}

	private List<CarrelloDto> toDtos(List<Carrello> carrelli) {
		if (carrelli.isEmpty()) {
			return List.of();
		}
		String me = utenteCorrente();
		Map<UUID, CarrelloDto> byId = new HashMap<>();
		List<CarrelloDto> result = new ArrayList<>();
		for (Carrello c : carrelli) {
			CarrelloDto dto = new CarrelloDto()
					.setId(c.getId())
					.setRepo(c.getRepo())
					.setNome(c.getNome())
					.setDescrizione(c.getDescrizione())
					.setRegistrato(c.getRegistrato());
			byId.put(c.getId(), dto);
			result.add(dto);
		}
		for (Object[] row : carrelloUtenteDao.findMembri(byId.keySet())) {
			CarrelloUtente cu = (CarrelloUtente) row[0];
			Utente u = (Utente) row[1];
			CarrelloDto dto = byId.get(cu.getIdCarrello());
			dto.getUtenti().add(new CarrelloDto.CarrelloUtenteDto(u.getId(), u.getUsername(), cu.getStato()));
			if (u.getId().equals(me)) {
				dto.setStato(cu.getStato());
			}
		}
		for (Object[] row : carrelloOggettoDao.countByCarrelli(byId.keySet())) {
			byId.get((UUID) row[0]).setNumeroOggetti(((Number) row[1]).longValue());
		}
		return result;
	}

}
