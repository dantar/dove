package it.dantar.cav.mvc;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Carts (carrelli) of the logged user. Every /carrello/{id} route requires membership. */
@RestController
@RequiredArgsConstructor
public class CarrelloController {

	private final CarrelloService service;

	@GetMapping("/carrello")
	public List<CarrelloDto> carrelli() {
		return service.carrelliUtente();
	}

	@PostMapping("/carrello")
	public CarrelloDto crea(@RequestBody CarrelloForm form) {
		return service.carrelloDto(service.crea(form));
	}

	@GetMapping("/carrello/{id}")
	public CarrelloBrowseDto browse(@PathVariable UUID id) {
		return service.browse(id);
	}

	@PostMapping("/carrello/{id}")
	public CarrelloDto aggiorna(@PathVariable UUID id, @RequestBody CarrelloForm form) {
		service.aggiorna(id, form);
		return service.carrelloDto(id);
	}

	@PostMapping("/carrello/{id}/stato/{stato}")
	public CarrelloDto setStato(@PathVariable UUID id, @PathVariable String stato) {
		service.setStato(id, stato);
		return service.carrelloDto(id);
	}

	@DeleteMapping("/carrello/{id}/utente")
	public boolean esci(@PathVariable UUID id) {
		service.esci(id);
		return true;
	}

	@GetMapping("/carrello/{id}/candidati")
	public List<UtenteShortDto> candidati(@PathVariable UUID id) {
		return service.candidati(id);
	}

	@PostMapping("/carrello/{id}/utente/{idUtente}")
	public CarrelloDto aggiungiUtente(@PathVariable UUID id, @PathVariable String idUtente) {
		service.aggiungiUtente(id, idUtente);
		return service.carrelloDto(id);
	}

	@PutMapping("/carrello/{id}/oggetto/{idOggetto}")
	public CarrelloDto seleziona(@PathVariable UUID id, @PathVariable String idOggetto) {
		service.seleziona(id, idOggetto);
		return service.carrelloDto(id);
	}

	@DeleteMapping("/carrello/{id}/oggetto/{idOggetto}")
	public CarrelloDto deseleziona(@PathVariable UUID id, @PathVariable String idOggetto) {
		service.deseleziona(id, idOggetto);
		return service.carrelloDto(id);
	}

	@PostMapping("/carrello/{id}/sposta/{idPosto}")
	public CarrelloBrowseDto sposta(@PathVariable UUID id, @PathVariable String idPosto) {
		service.sposta(id, idPosto);
		return service.browse(id);
	}

}
