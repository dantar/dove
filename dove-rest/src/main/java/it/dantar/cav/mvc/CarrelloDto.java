package it.dantar.cav.mvc;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@Accessors(chain = true)
public class CarrelloDto {

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class CarrelloUtenteDto {
		String id;
		String username;
		String stato;
	}

	UUID id;
	String repo;
	String nome;
	String descrizione;
	LocalDateTime registrato;
	/** state of the logged user in this cart */
	String stato;
	List<CarrelloUtenteDto> utenti = new ArrayList<>();
	long numeroOggetti;

}
