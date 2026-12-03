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
@IdClass(CarrelloUtente.Pk.class)
public class CarrelloUtente {

	public static final String ATTIVO = "attivo";
	public static final String INATTIVO = "inattivo";

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Pk implements Serializable {
		private static final long serialVersionUID = 1L;
		UUID idCarrello;
		String idUtente;
	}

	@Id
	UUID idCarrello;
	@Id
	String idUtente;
	String stato;
	@Column(name = "registrato", insertable = false, updatable = false)
	private LocalDateTime registrato;

}
