package it.dantar.cav.mvc;

import java.util.ArrayList;
import java.util.List;

import it.dantar.cav.entities.Posto;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@Accessors(chain = true)
public class PostoTreeNodeDto {

	String repo;
	Posto posto;
	List<PostoTreeNodeDto> posti = new ArrayList<>();
	long numeroOggetti;

}
