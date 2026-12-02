package org.twelve.entitir.bff.model;

import java.util.Locale;

/** Pack counts for one-time synthetic datasets; each pack has 100 actual cells. */
public enum ScaleProfile {
  S(50),
  M(200),
  L(500);

  private final int packs;

  ScaleProfile(int packs) {
    this.packs = packs;
  }

  public static ScaleProfile fromCode(String raw) {
    if (raw == null || raw.isBlank()) return S;
    return switch (raw.trim().toUpperCase(Locale.ROOT)) {
      case "S", "SMALL" -> S;
      case "M", "MEDIUM" -> M;
      case "L", "LARGE" -> L;
      default -> throw new IllegalArgumentException("Unknown scale: " + raw);
    };
  }

  public int batteryPacks() {
    return packs;
  }
}
