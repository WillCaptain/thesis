package org.twelve.entitir.bff.schema;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.twelve.entitir.bff.model.AttributeSpec;

/**
 * Loads and validates the battery engineering attributes across the ontology entities from {@code
 * battery-failure-poc/docs/ontology_world/*.csv}.
 */
public final class BffDictionaryLoader {

  private static final List<String> CSV_FILES =
      List.of("core_usage_quality_knowledge.csv", "process.csv", "bom.csv", "pack.csv");

  private static final String EXPECTED_HEADER =
      "entity,attribute,name_zh,type,unit,lsl,usl,typical_low,typical_high,preference,criticality,mechanisms,sim,source_system,description";

  private final List<AttributeSpec> allAttributes;
  private final Map<String, List<AttributeSpec>> attributesByEntity;
  private final Map<String, AttributeSpec> attributesByFullCode;

  public BffDictionaryLoader(Path dictionaryDir) {
    Map<String, String> domainByEntity = BffEntityTopology.domainByEntityMap();
    List<AttributeSpec> all = new ArrayList<>();
    Map<String, List<AttributeSpec>> byEntity = new LinkedHashMap<>();
    Map<String, AttributeSpec> byCode = new LinkedHashMap<>();

    for (String fileName : CSV_FILES) {
      Path csvPath = dictionaryDir.resolve(fileName);
      if (!Files.exists(csvPath)) {
        throw new IllegalStateException("Missing dictionary CSV file: " + csvPath.toAbsolutePath());
      }
      try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
        String header = reader.readLine();
        if (header == null || !header.trim().equals(EXPECTED_HEADER)) {
          throw new IllegalStateException("Invalid CSV header in " + fileName + ": " + header);
        }
        String line;
        int lineNo = 1;
        while ((line = reader.readLine()) != null) {
          lineNo++;
          if (line.isBlank()) continue;
          String[] cols = line.split(",", -1);
          if (cols.length != 15) {
            throw new IllegalStateException(
                "Expected 15 columns at "
                    + fileName
                    + ":"
                    + lineNo
                    + " but found "
                    + cols.length
                    + ": "
                    + line);
          }
          String entity = cols[0].trim();
          String domain = domainByEntity.get(entity);
          if (domain == null) {
            throw new IllegalStateException(
                "Unknown entity '" + entity + "' at " + fileName + ":" + lineNo);
          }
          AttributeSpec spec =
              new AttributeSpec(
                  domain,
                  entity,
                  cols[1].trim(),
                  cols[2].trim(),
                  cols[3].trim(),
                  cols[4].trim(),
                  parseOptDouble(cols[5]),
                  parseOptDouble(cols[6]),
                  parseOptDouble(cols[7]),
                  parseOptDouble(cols[8]),
                  cols[9].trim().isEmpty() ? "none" : cols[9].trim(),
                  cols[10].trim().isEmpty() ? "NORMAL" : cols[10].trim(),
                  AttributeSpec.parseMechanisms(cols[11]),
                  cols[12].trim(),
                  cols[13].trim(),
                  cols[14].trim());
          all.add(spec);
          byEntity.computeIfAbsent(entity, k -> new ArrayList<>()).add(spec);
          byCode.put(spec.fullCode(), spec);
        }
      } catch (IOException e) {
        throw new RuntimeException("Failed to read dictionary CSV: " + csvPath, e);
      }
    }

    this.allAttributes = List.copyOf(all);
    Map<String, List<AttributeSpec>> immutableByEntity = new LinkedHashMap<>();
    byEntity.forEach((k, v) -> immutableByEntity.put(k, List.copyOf(v)));
    this.attributesByEntity = Collections.unmodifiableMap(immutableByEntity);
    this.attributesByFullCode = Collections.unmodifiableMap(byCode);
  }

  public static BffDictionaryLoader loadDefault() {
    return new BffDictionaryLoader(resolveDefaultDictionaryDir());
  }

  public static List<AttributeSpec> loadAll() {
    return loadDefault().allAttributes();
  }

  public static Map<String, List<AttributeSpec>> loadByEntity() {
    return loadDefault().attributesByEntity();
  }

  public static Path resolveDefaultDictionaryDir() {
    String configured = System.getenv("BFF_DICTIONARY_DIR");
    if (configured != null && !configured.isBlank())
      return Path.of(configured).toAbsolutePath().normalize();
    List<Path> candidates =
        List.of(Path.of("battery-failure-poc/docs/ontology_world"), Path.of("docs/ontology_world"));
    for (Path p : candidates) {
      if (Files.isDirectory(p) && Files.exists(p.resolve("process.csv"))) {
        return p.toAbsolutePath().normalize();
      }
    }
    throw new IllegalStateException(
        "Cannot locate battery-failure-poc/docs/ontology_world directory; set BFF_DICTIONARY_DIR"
            + " to the dictionary directory");
  }

  private static Double parseOptDouble(String raw) {
    if (raw == null || raw.isBlank()) return null;
    return Double.parseDouble(raw.trim());
  }

  public List<AttributeSpec> allAttributes() {
    return allAttributes;
  }

  public List<AttributeSpec> attributesForEntity(String entityName) {
    return attributesByEntity.getOrDefault(entityName, List.of());
  }

  public AttributeSpec findAttribute(String entityName, String attributeName) {
    return attributesByFullCode.get(entityName + "." + attributeName);
  }

  public AttributeSpec findAttribute(String fullCode) {
    return attributesByFullCode.get(fullCode);
  }

  public Map<String, List<AttributeSpec>> attributesByEntity() {
    return attributesByEntity;
  }
}
