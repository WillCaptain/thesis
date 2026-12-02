package org.twelve.entitir.bff.schema;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.twelve.entitir.bff.model.AttributeSpec;
import org.twelve.entitir.bff.model.EntityTopologySpec;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.schema.EntitySchema;
import org.twelve.entitir.ontology.world.OntologyWorld;

/** Builds the dictionary-driven battery ontology with Outline standard CRUD actions. */
public final class BffWorldSchemas {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private BffWorldSchemas() {}

  /** Generates the JSON entity definitions in topological order for {@link OntologyWorld}. */
  public static List<String> buildEntityDefinitions(BffDictionaryLoader dictionary) {
    List<String> defs = new ArrayList<>();
    for (EntityTopologySpec entitySpec : BffEntityTopology.allEntities()) {
      Map<String, Object> json = new LinkedHashMap<>();
      json.put("class", entitySpec.entityName());
      json.put("class type", "entity");
      json.put("plural", entitySpec.pluralName());
      json.put("description", entitySpec.titleZh() + " — " + entitySpec.description());
      json.put("~create", true);
      json.put("update", true);
      json.put("delete", true);

      // 1. Forward FK edges (Entitir.convertAll automatically synthesizes reverse edges on parents)
      for (Map.Entry<String, String> edge : entitySpec.forwardEdges().entrySet()) {
        boolean required =
            (edge.getValue().equals("BatteryPack")
                    && !Set.of("BatteryCell", "PackIdentityLink").contains(entitySpec.entityName()))
                || (edge.getValue().equals("BatteryCell")
                    && !entitySpec.entityName().equals("IdentityLink"))
                || (edge.getValue().equals("MaterialLot")
                    && entitySpec.entityName().endsWith("Quality"));
        json.put(edge.getKey(), edge.getValue() + (required ? "" : "?"));
      }

      // 2. Business attributes from the CSV dictionary
      List<AttributeSpec> attrs = dictionary.attributesForEntity(entitySpec.entityName());
      for (AttributeSpec attr : attrs) {
        boolean required =
            Set.of(
                    "BatteryPack.pack_sn",
                    "BatteryCell.cell_sn",
                    "PackCellBinding.position_code",
                    "PackCellBinding.valid_from")
                .contains(attr.fullCode());
        json.put(attr.attribute(), attr.outlinePrimitiveType() + (required ? "" : "?"));
      }

      try {
        defs.add(MAPPER.writeValueAsString(json));
      } catch (Exception e) {
        throw new RuntimeException(
            "Failed to serialize JSON schema for " + entitySpec.entityName(), e);
      }
    }
    return List.copyOf(defs);
  }

  public static OntologyWorld buildWorld(SQLiteRepository repo) {
    return buildWorld(repo, BffDictionaryLoader.loadDefault());
  }

  public static void createAllTables(SQLiteRepository repo, OntologyWorld world) {
    for (EntitySchema schema : world.schemas().values()) {
      repo.createTable(schema);
      repo.createFkIndexes(schema);
    }
  }

  public static OntologyWorld buildWorld(SQLiteRepository repo, BffDictionaryLoader dictionary) {
    List<String> defs = buildEntityDefinitions(dictionary);
    OntologyWorld world =
        OntologyWorld.builder().definitions(defs).repository(repo).withStandardActions().build();

    // Ensure all tables and FK indexes exist in SQLite
    for (EntitySchema schema : world.schemas().values()) {
      repo.createTable(schema);
      repo.createFkIndexes(schema);
    }
    return world;
  }
}
