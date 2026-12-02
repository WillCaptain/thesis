package org.twelve.entitir.bff.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.twelve.entitir.bff.schema.BffDictionaryLoader;
import org.twelve.entitir.bff.schema.BffWorldSchemas;
import org.twelve.entitir.ontology.compile.PublishedMetaSource;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.effect.ExpressionEffect;
import org.twelve.entitir.ontology.effect.ExpressionEffectAnalyzer;
import org.twelve.entitir.ontology.runtime.LazySetValue;
import org.twelve.entitir.ontology.world.OntologyWorld;
import org.twelve.gcp.interpreter.value.Value;

/** The sole owner of a resident world; all business data crosses its Outline boundary. */
public final class BffOutlineWorld implements AutoCloseable {
  private static final ObjectMapper JSON = new ObjectMapper();
  private final FileChannel ownerLock;
  private final SQLiteRepository repository;
  private final OntologyWorld world;
  private final BffDictionaryLoader dictionary;
  private final String instanceId = UUID.randomUUID().toString();
  private final String datasetId;
  private final String schemaVersion;
  private long revision;

  public BffOutlineWorld(Path database) throws Exception {
    this(database, BffDictionaryLoader.loadDefault());
  }

  public BffOutlineWorld(Path database, BffDictionaryLoader dictionary) throws Exception {
    this.dictionary = dictionary;
    Path absolute = database.toAbsolutePath().normalize();
    Files.createDirectories(absolute.getParent());
    ownerLock =
        FileChannel.open(
            absolute.resolveSibling(absolute.getFileName() + ".owner.lock"),
            StandardOpenOption.CREATE,
            StandardOpenOption.WRITE);
    try {
      if (ownerLock.tryLock() == null)
        throw new IllegalStateException("This dataset already has a resident owner");
      Path identity = absolute.resolveSibling(absolute.getFileName() + ".dataset-id");
      if (Files.exists(absolute) && Files.size(absolute) > 0 && !Files.exists(identity))
        throw new IllegalStateException(
            "Untagged/legacy database; use a new batch-world database. Existing data was not"
                + " changed.");
      if (!Files.exists(identity)) Files.writeString(identity, UUID.randomUUID().toString());
      datasetId = Files.readString(identity).trim();
      var digest = MessageDigest.getInstance("SHA-256");
      var json = JSON;
      digest.update(json.writeValueAsBytes(BffWorldSchemas.buildEntityDefinitions(dictionary)));
      schemaVersion =
          HexFormat.of()
              .formatHex(digest.digest(json.writeValueAsBytes(dictionary.allAttributes())));
      Path schemaTag = absolute.resolveSibling(absolute.getFileName() + ".schema-version");
      Path modelFile = absolute.resolveSibling(absolute.getFileName() + ".model.json");
      ObjectNode model = modelStructure(BffWorldSchemas.buildEntityDefinitions(dictionary));
      if (Files.exists(schemaTag) && !Files.readString(schemaTag).equals(schemaVersion)) {
        if (!Files.exists(modelFile)) throw new IllegalStateException("Existing model has no migration baseline; explicitly import its facts into the fixed final database first");
        verifyCompatibleModel(JSON.readTree(Files.readString(modelFile)), model);
      }
      repository = new SQLiteRepository("jdbc:sqlite:" + absolute);
      try {
        world = BffWorldSchemas.buildWorld(repository, dictionary);
        var meta = new PublishedMetaSource(world.entityOutlineCode(), "");
        var compiled = world.compileService().buildPublished(meta);
        if (!compiled.success())
          throw new IllegalStateException("World compilation failed: " + compiled.errors());
        world.attachPublishedForest(compiled.asf(), meta);
        world.preparePublishedRuntime();
        world.eval("batteryPacks.count()");
      Files.writeString(modelFile, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(model));
      Files.writeString(schemaTag, schemaVersion);
      } catch (Exception failure) {
        repository.close();
        throw failure;
      }
    } catch (Exception failure) {
      ownerLock.close();
      throw failure;
    }
  }

  private static ObjectNode modelStructure(List<String> definitions) throws Exception {
    ObjectNode model = JSON.createObjectNode();
    for (String definition : definitions) {
      ObjectNode entity = (ObjectNode) JSON.readTree(definition);
      String name = entity.get("class").asText();
      entity.remove(List.of("class", "class type", "plural", "description", "~create", "update", "delete"));
      model.set(name, entity);
    }
    return model;
  }

  private static void verifyCompatibleModel(JsonNode previous, JsonNode current) {
    previous.fields().forEachRemaining(entity -> {
      JsonNode next = current.path(entity.getKey());
      if (next.isMissingNode()) throw new IllegalStateException("Model removal requires an explicit migration in the existing database: " + entity.getKey());
      entity.getValue().fields().forEachRemaining(field -> {
        if (!field.getValue().equals(next.path(field.getKey())))
          throw new IllegalStateException("Model type/removal requires explicit migration: " + entity.getKey() + "." + field.getKey());
      });
      next.fields().forEachRemaining(field -> {
        if (!entity.getValue().has(field.getKey()) && !field.getValue().asText().endsWith("?"))
          throw new IllegalStateException("New required field requires migration: " + entity.getKey() + "." + field.getKey());
      });
    });
  }

  public synchronized Object execute(String code, boolean readOnly) throws Exception {
    if (code == null || code.isBlank() || code.length() > 262144)
      throw new IllegalArgumentException("Outline code must contain 1–262144 characters");
    if (readOnly) {
      var compiled =
          world
              .compileService()
              .inferExecutionOnPublished(
                  world.publishedForest(), world.publishedMetaSource(), "battery-query", code);
      if (!compiled.success())
        throw new IllegalArgumentException("OUTLINE_INVALID: " + compiled.errors());
      var effect = ExpressionEffectAnalyzer.analyze(world, code);
      if (!effect.typeClean())
        throw new IllegalArgumentException("OUTLINE_INVALID: " + effect.diagnostics());
      if (effect.effect() != ExpressionEffect.Read)
        throw new SecurityException("READ_ONLY: mutating or opaque calls are prohibited");
    } else {
      // Invalidate before execution, including failure after partial writes; never claim rollback.
      revision++;
    }
    Value result = world.evalWithin(code, Map.of(), 30000);
    if (result instanceof LazySetValue)
      throw new IllegalArgumentException(
          "Finish the collection with .take(n).to_list() or a scalar terminal");
    return result == null ? null : result.toJava();
  }

  public synchronized Map<String, Object> version() {
    Map<String, Object> values = new LinkedHashMap<>();
    values.put("worldInstanceId", instanceId);
    values.put("datasetId", datasetId);
    values.put("schemaVersion", schemaVersion);
    values.put("dataRevision", revision);
    return values;
  }

  /** Generated seed statements still execute Outline; this only groups commits. */
  public synchronized <T> T batch(Supplier<T> body) {
    revision++;
    return repository.inTransaction(body);
  }

  public synchronized long create(String entity, Map<String, Object> values) throws Exception {
    var schema = world.schemas().get(entity);
    if (schema == null) throw new IllegalArgumentException("Unknown entity: " + entity);
    var json = JSON;
    StringBuilder argument = new StringBuilder();
    for (var entry : values.entrySet()) {
      if (entry.getKey().equals("id") || !schema.dbColumns().containsKey(entry.getKey()))
        throw new IllegalArgumentException("Unknown seed field: " + entity + "." + entry.getKey());
      if (!argument.isEmpty()) argument.append(",");
      argument.append(entry.getKey()).append("=").append(json.writeValueAsString(entry.getValue()));
    }
    String plural = schema.collectionType();
    String collection = Character.toLowerCase(plural.charAt(0)) + plural.substring(1);
    return ((Number) execute(collection + ".create({" + argument + "}).id", false)).longValue();
  }

  public BffDictionaryLoader dictionary() {
    return dictionary;
  }

  public OntologyWorld world() {
    return world;
  }

  @Override
  public synchronized void close() {
    try {
      repository.close();
    } finally {
      try {
        ownerLock.close();
      } catch (IOException failure) {
        throw new UncheckedIOException(failure);
      }
    }
  }
}
