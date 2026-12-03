package it.dantar.cav.mvc;

import it.dantar.cav.entities.Utente;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UtenteShortDto {

	String id;
	String username;

	public static UtenteShortDto of(Utente utente) {
		return utente == null ? null : new UtenteShortDto(utente.getId(), utente.getUsername());
	}

}
