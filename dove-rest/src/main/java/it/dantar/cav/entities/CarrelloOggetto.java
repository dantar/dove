package it.dantar.cav.entities;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@Accessors(chain = true)
@Entity
@IdClass(CarrelloOggetto.Pk.class)
public class CarrelloOggetto {

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Pk implements Serializable {
		private static final long serialVersionUID = 1L;
		UUID idCarrello;
		String idOggetto;
	}

	@Id
	UUID idCarrello;
	@Id
	String idOggetto;
	/** utente.id of the user who selected the item */
	String idUtente;
	@Column(name = "registrato", insertable = false, updatable = false)
	private LocalDateTime registrato;

}
