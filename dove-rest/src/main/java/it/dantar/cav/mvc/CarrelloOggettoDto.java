package it.dantar.cav.mvc;

import java.time.LocalDateTime;

import it.dantar.cav.entities.Oggetto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarrelloOggettoDto {

	Oggetto oggetto;
	/** user who selected the item, null if the account no longer exists */
	UtenteShortDto utente;
	LocalDateTime registrato;

}
