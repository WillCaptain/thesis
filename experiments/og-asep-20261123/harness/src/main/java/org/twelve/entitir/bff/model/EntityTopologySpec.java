package org.twelve.entitir.bff.model;

import java.util.Map;

/**
 * Defines the structural metadata and forward foreign-key edges for one of the 40 cohesive ontology
 * entities in the LFP 150Ah Battery Failure Factor World.
 */
public record EntityTopologySpec(
    String domain,
    String entityName,
    String pluralName,
    String titleZh,
    String description,
    Map<String, String> forwardEdges) {
  public String tableName() {
    return entityName.toLowerCase();
  }

  public String chineseName() {
    return titleZh;
  }

  public String descriptionZh() {
    return description;
  }

  public Map<String, String> singleEdges() {
    return forwardEdges;
  }
}
