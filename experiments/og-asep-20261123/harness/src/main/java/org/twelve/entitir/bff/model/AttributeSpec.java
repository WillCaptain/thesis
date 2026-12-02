package org.twelve.entitir.bff.model;

import java.util.Arrays;
import java.util.List;

/**
 * Immutable metadata specification for one business attribute loaded from {@code
 * docs/battory-failure-factor-poc/ontology_world/*.csv}.
 */
public record AttributeSpec(
    String domain,
    String entity,
    String attribute,
    String nameZh,
    String type,
    String unit,
    Double lsl,
    Double usl,
    Double typicalLow,
    Double typicalHigh,
    String preference,
    String criticality,
    List<String> mechanisms,
    String sim,
    String sourceSystem,
    String description) {
  private static String formatNum(double v) {
    if (Math.abs(v - Math.rint(v)) < 1e-9) {
      return String.valueOf((long) Math.rint(v));
    }
    return String.format("%.4f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
  }

  public static List<String> parseMechanisms(String raw) {
    if (raw == null || raw.isBlank()) return List.of();
    return Arrays.stream(raw.split(";")).map(String::trim).filter(s -> !s.isEmpty()).toList();
  }

  public String fullCode() {
    return entity + "." + attribute;
  }

  public String entityName() {
    return entity;
  }

  public String fieldName() {
    return attribute;
  }

  public String chineseName() {
    return nameZh;
  }

  public String valueType() {
    return type;
  }

  public String outlineType() {
    return outlinePrimitiveType();
  }

  public Double nominalValue() {
    return targetValue();
  }

  public String polarity() {
    return preference;
  }

  public String failureRelevanceZh() {
    return description;
  }

  public List<String> enumValues() {
    if (sim != null && sim.startsWith("enum:")) {
      return Arrays.stream(sim.substring(5).split("\\|"))
          .map(String::trim)
          .filter(s -> !s.isEmpty())
          .toList();
    }
    return List.of();
  }

  /** Maps the CSV type (including domain enum aliases) to an Entitir Outline primitive type. */
  public String outlinePrimitiveType() {
    return switch (type) {
      case "Int", "Long", "Double", "Float", "String", "Bool" -> type;
      default -> "String";
    };
  }

  public boolean isNumeric() {
    String p = outlinePrimitiveType();
    return "Int".equals(p) || "Long".equals(p) || "Double".equals(p) || "Float".equals(p);
  }

  public Double targetValue() {
    if (typicalLow != null && typicalHigh != null) {
      return Math.round(((typicalLow + typicalHigh) / 2.0) * 10000.0) / 10000.0;
    }
    if (lsl != null && usl != null) {
      return Math.round(((lsl + usl) / 2.0) * 10000.0) / 10000.0;
    }
    return null;
  }

  public boolean isOutOfSpec(double value) {
    if (lsl != null && value < lsl - 1e-9) return true;
    return usl != null && value > usl + 1e-9;
  }

  public String violationDirection(double value) {
    if (usl != null && value > usl + 1e-9) return "ABOVE_USL";
    if (lsl != null && value < lsl - 1e-9) return "BELOW_LSL";
    return "IN_SPEC";
  }

  public String preferenceLabelZh() {
    return switch (preference == null ? "none" : preference) {
      case "higher_better" -> "越大越好 (↑)";
      case "lower_better" -> "越小越好 (↓)";
      case "nominal_best" -> "靶心最佳 (◎)";
      default -> "背景/标识 (-)";
    };
  }

  public String specRangeText() {
    if (lsl == null && usl == null) return "-";
    String lo = lsl == null ? "-∞" : formatNum(lsl);
    String hi = usl == null ? "+∞" : formatNum(usl);
    return "[" + lo + ", " + hi + "]" + (unit == null || unit.isEmpty() ? "" : " " + unit);
  }
}
