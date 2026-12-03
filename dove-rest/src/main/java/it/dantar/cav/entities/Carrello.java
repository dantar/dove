package it.dantar.cav.entities;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@Entity
public class Carrello {

	@Id
	UUID id;
	String repo;
	String nome;
	String descrizione;
	@Column(name = "registrato", insertable = false, updatable = false)
	private LocalDateTime registrato;
	@Column(name = "modificato", insertable = false, updatable = false)
	private LocalDateTime modificato;

}
