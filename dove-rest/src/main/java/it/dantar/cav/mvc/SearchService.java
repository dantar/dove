package it.dantar.cav.mvc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.dantar.cav.entities.Oggetto;
import it.dantar.cav.entities.OggettoDao;
import it.dantar.cav.entities.RepoSchemi;
import it.dantar.cav.entities.RepoSchemiDao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class SearchService {

	public static final String VALUES = "values";
	public static final String SCHEDA = "scheda";
	
	@PersistenceContext
	private EntityManager em;
	private final OggettoDao oggettoDao;
	private final RepoSchemiDao repoSchemiDao;

	@Data
	private static class SpecificationBuilderRegistry<T> {
		private Map<String, SpecificationBuilder<T>> registry = new HashMap<>();

		public SpecificationBuilderRegistry<T> registerSpecificationBuilder(String key, SpecificationBuilder<T> sb) {
			registry.put(key, sb);
			return this;
		}

		public SpecificationBuilder<T> getSpecificationBuilder(String tipo) {
			return registry.get(tipo);
		}
	}
	
	static Expression<String> jsonbExtractPathText(CriteriaBuilder cb, Expression<Object> json, String... path) {
		List<Expression> ll = new ArrayList();
		ll.add(json);
		ll.addAll(Arrays.asList(path).stream().map(s -> cb.literal(s)).toList());
		Expression[] literals = ll.toArray(new Expression[0]);
		return cb.function("jsonb_extract_path_text", String.class, literals);
	}
	
	static Expression<Object> jsonbExtractPath(CriteriaBuilder cb, Expression<Object> json, String... path) {
		List<Expression> ll = new ArrayList();
		ll.add(json);
		ll.addAll(Arrays.asList(path).stream().map(s -> cb.literal(s)).toList());
		Expression[] literals = ll.toArray(new Expression[0]);
		return cb.function("jsonb_extract_path", Object.class, literals);
	}
	
	static Expression<Boolean> jsonbPathMatch(CriteriaBuilder cb, Expression<Object> json, String jsonpath) {
		return cb.function("jsonb_path_match", Boolean.class, json, cb.literal(jsonpath)) ;
	}
	
	/** Literal string for a SQL/JSON path expression: double-quoted, with backslash and quote escaped. */
	static String jsonPathString(String value) {
		return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

	@Data
	@JsonIgnoreProperties(ignoreUnknown = true)
	static class SearchRequestFormCriteriaText {
		static final String CONTAINS = "contains";
		static final String EQUALS = "equals";
		String text;
		String operator;
		@JsonProperty("case")
		boolean matchCase;
	}

	/** Escapes the LIKE wildcards (and the escape char itself) so the text is matched literally. */
	static String escapeLike(String text) {
		return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}

	/** contains/equals on a text expression; lower-cased on both sides unless matchCase. */
	static Predicate textPredicate(CriteriaBuilder cb, Expression<String> dbValue, SearchRequestFormCriteriaText c) {
		String searchedText = Optional.ofNullable(c.getText()).orElse("");
		if (!c.isMatchCase()) {
			dbValue = cb.lower(dbValue);
			searchedText = searchedText.toLowerCase();
		}
		String operator = Optional.ofNullable(c.getOperator()).orElse(SearchRequestFormCriteriaText.CONTAINS);
		switch (operator) {
		case SearchRequestFormCriteriaText.CONTAINS:
			return cb.like(dbValue, "%" + escapeLike(searchedText) + "%", '\\');
		case SearchRequestFormCriteriaText.EQUALS:
			return cb.equal(dbValue, searchedText);
		default:
			throw new IllegalArgumentException("Unexpected value: " + operator);
		}
	}

	@SneakyThrows(JsonProcessingException.class)
	static SearchRequestFormCriteriaText readTextCriteria(JsonNode criteria) {
		return new ObjectMapper().treeToValue(criteria, SearchRequestFormCriteriaText.class);
	}

	/** Matches a plain string value: shared by the "text" (multi-line) and "string" (single-line) campo types. */
	private static final SpecificationBuilder<Oggetto> TEXT_SPECIFICATION_BUILDER = new SpecificationBuilder<Oggetto>() {
		@Override
		public Specification<Oggetto> toSpecification(SchemaWorker worker, SchemaCampoReader campo, SearchRequestFormCriteria criteria) {
			log.info("Search by {} {}", campo.getTipo(), criteria);
			SearchRequestFormCriteriaText c = readTextCriteria(criteria.getCriteria());
			return (oggetto, query, cb) -> textPredicate(cb,
					jsonbExtractPathText(cb, oggetto.get(SCHEDA), VALUES, campo.getId()), c);
		}
	};

	/** tipo "nome": the oggetto.nome column. */
	static Specification<Oggetto> nomeSpecification(SearchRequestFormCriteria criteria) {
		SearchRequestFormCriteriaText c = readTextCriteria(criteria.getCriteria());
		return (oggetto, query, cb) -> textPredicate(cb, oggetto.get("nome"), c);
	}

	/** tipo "id": the oggetto id, always case-insensitive (so a typed uuid prefix matches). */
	static Specification<Oggetto> idSpecification(SearchRequestFormCriteria criteria) {
		SearchRequestFormCriteriaText c = readTextCriteria(criteria.getCriteria());
		c.setMatchCase(false);
		c.setText(Optional.ofNullable(c.getText()).orElse("").trim());
		return (oggetto, query, cb) -> textPredicate(cb, oggetto.get("id"), c);
	}

	protected static final SpecificationBuilderRegistry<Oggetto> SPECBUILDER = new SpecificationBuilderRegistry<Oggetto>()
			.registerSpecificationBuilder("text", TEXT_SPECIFICATION_BUILDER)
			.registerSpecificationBuilder("string", TEXT_SPECIFICATION_BUILDER)
			.registerSpecificationBuilder("chips", new SpecificationBuilder<Oggetto>() {
				@Data
				static class SearchRequestFormCriteriaChips {
					static final String ALL = "all";
					static final String ANY = "any";
					List<String> options;
					String operator;
				}
				@Override
				@SneakyThrows({JsonProcessingException.class, IllegalArgumentException.class})
				public Specification<Oggetto> toSpecification(SchemaWorker worker, SchemaCampoReader campo, SearchRequestFormCriteria criteria) {
					log.info("Search by CHIPS {}", criteria);
					ObjectMapper mapper = new ObjectMapper();
					SearchRequestFormCriteriaChips c = mapper.treeToValue(criteria.getCriteria(), SearchRequestFormCriteriaChips.class);
					List<String> options = Optional.ofNullable(c.getOptions()).orElse(List.of());
					if (options.isEmpty()) {
						return (oggetto, query, cb) -> cb.conjunction();
					}
					// default "all": l'oggetto deve avere tutti i chip; "any" (compatibilità): almeno uno
					String join = SearchRequestFormCriteriaChips.ANY.equals(c.getOperator()) ? " || " : " && ";
					String path = String.join(join, options
							.stream()
							.map(token -> String.format("exists($.values.%s[*] ? (@ == %s))",
									jsonPathString(criteria.getCampo()), jsonPathString(token)))
							.toList()
							);
					return (oggetto, query, cb) -> cb.isTrue(jsonbPathMatch(cb, oggetto.get(SCHEDA), path));
				}
			})
			.registerSpecificationBuilder("stars", new SpecificationBuilder<Oggetto>() {
				@Data
				@JsonIgnoreProperties(ignoreUnknown = true)
				static class SearchRequestFormCriteriaStars {
					Integer minValue;
					Integer maxValue;
				}
				@Override
				@SneakyThrows({JsonProcessingException.class, IllegalArgumentException.class})
				public Specification<Oggetto> toSpecification(SchemaWorker worker, SchemaCampoReader campo, SearchRequestFormCriteria criteria) {
					log.info("Search by STARS {}", criteria);
					SearchRequestFormCriteriaStars c = new ObjectMapper().treeToValue(criteria.getCriteria(), SearchRequestFormCriteriaStars.class);
					int min = Optional.ofNullable(c.getMinValue()).orElse(0);
					int max = Optional.ofNullable(c.getMaxValue()).orElse(0);
					if (min <= 0 && max <= 0) {
						return (oggetto, query, cb) -> cb.conjunction();
					}
					if (min > max) {
						int t = min; min = max; max = t;
					}
					// interi: nessun rischio di iniezione nel path
					String path = String.format("exists($.values.%s ? (@ >= %d && @ <= %d))",
							jsonPathString(criteria.getCampo()), min, max);
					return (oggetto, query, cb) -> cb.isTrue(jsonbPathMatch(cb, oggetto.get(SCHEDA), path));
				}
			})
			;
	
	private static interface SpecificationBuilder<T> {
		Specification<T> toSpecification(SchemaWorker worker, SchemaCampoReader campo, SearchRequestFormCriteria criteria);
	}
	
	@Data
	public static class SearchRequestFormCriteria {
		public static final String TIPO_NOME = "nome";
		public static final String TIPO_ID = "id";
		/** "schema" (default), "nome" or "id" */
		String tipo;
		String schema;
		String campo;
		JsonNode criteria;
	}
	
	@Data
	public static class SearchRequestForm {
		String repo;
		List<SearchRequestFormCriteria> query;
		Integer pageIndex = 0;
		Integer pageSize = 10;
		public PageRequest getPageRequest() {
			return PageRequest.of(pageIndex, pageSize);
		}
	}

	public Page<Oggetto> search(SearchRequestForm search) {		
		RepoWorker worker = repoSchemiDao
				.findById(search.getRepo())
				.map(repo -> RepoWorker.wrap(repo))
				.orElseThrow(IllegalArgumentException::new);
		List<Specification<Oggetto>> specifications = new ArrayList<>();
		// sempre limitata al repo della ricerca
		specifications.add((root, query, cb) -> cb.equal(root.get("repo"), search.getRepo()));
		search.query.stream().map(criteria -> toSpecification(worker, criteria)).forEach(specifications::add);
		return oggettoDao.findAll(andAllCriteria(specifications), search.getPageRequest());
	}

	private Specification<Oggetto> toSpecification(RepoWorker worker, SearchRequestFormCriteria criteria) {
		if (SearchRequestFormCriteria.TIPO_NOME.equals(criteria.getTipo())) {
			return nomeSpecification(criteria);
		}
		if (SearchRequestFormCriteria.TIPO_ID.equals(criteria.getTipo())) {
			return idSpecification(criteria);
		}
		return worker.toSpecification(criteria);
	}

	private Specification<Oggetto> andAllCriteria(List<Specification<Oggetto>> criteria) {
		return (root, query, cb) -> cb.and(
				criteria.stream()
				.map(s -> s.toPredicate(root, query, cb))
    			.toList()
    			.toArray(new Predicate[0])
    			)
        ;
	}

	@Data
	@JsonIgnoreProperties(ignoreUnknown = true)
	private static class SchemaReader {
		String id;
		String nome;
		List<SchemaCampoReader> campi;
	}

	@Data
	@JsonIgnoreProperties(ignoreUnknown = true)
	private static class SchemaCampoReader {
		String id;
		String nome;
		String tipo;
	}

	@Data
	private static class SchemaWorker {
		ObjectMapper mapper;
		RepoWorker repo;
		JsonNode schema;
		SchemaReader reader;
		@SneakyThrows
		static SchemaWorker wrap(RepoWorker repo, JsonNode schema) {
			ObjectMapper mapper = new ObjectMapper();
			SchemaWorker worker = new SchemaWorker();
			worker.setMapper(mapper);
			worker.setRepo(repo);
			worker.setSchema(schema);
			worker.setReader(mapper.treeToValue(schema, SchemaReader.class));
			return worker;
		}
		public Specification<Oggetto> toSpecification(SearchRequestFormCriteria criteria) {
			return this.reader.getCampi()
			.stream()
			.filter(c -> Objects.equals(c.getId(), criteria.getCampo()))
			.findAny()
			.map(campo -> this.toSpecification(campo, criteria))
			.orElseThrow(IllegalArgumentException::new)
			;
		}
		private Specification<Oggetto> toSpecification(SchemaCampoReader campo, SearchRequestFormCriteria criteria) {
			return Optional
					.ofNullable(SPECBUILDER.getSpecificationBuilder(campo.getTipo()))
					.map(sb -> sb.toSpecification(this, campo, criteria))
					.orElseThrow(() -> new IllegalArgumentException(String.format("Tipo campo %s has no Specification Builder", campo.getTipo())));
		}
	}
	
	@Data
	private static class RepoWorker {
		RepoSchemi repo;
		Map<String, SchemaWorker> schemi = new HashMap<>();
		static RepoWorker wrap(RepoSchemi repo) {
			RepoWorker worker = new RepoWorker();
			worker.setRepo(repo);
			repo.getSchemi().forEach(s -> worker.addSchema(s));
			return worker;
		}
		
		private void addSchema(JsonNode schema) {
			schemi.put(schema.get("id").asText(), SchemaWorker.wrap(this, schema));
		}

		public Specification<Oggetto> toSpecification(SearchRequestFormCriteria criteria) {
			return schemi.get(criteria.schema).toSpecification(criteria);
		}
	
	}
	
}
