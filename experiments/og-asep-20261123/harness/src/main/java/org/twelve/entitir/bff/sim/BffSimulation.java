package org.twelve.entitir.bff.sim;

import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.twelve.entitir.bff.model.AttributeSpec;
import org.twelve.entitir.bff.server.BffOutlineWorld;

/** Synthetic public-CTP reference data. It supplies observations, never a diagnosis service. */
public final class BffSimulation {
  private static final long DAY = 86400000L;
  private static final long BASE = Instant.parse("2026-01-01T00:00:00Z").toEpochMilli();
  private final BffOutlineWorld world;
  private final Random random;
  private final Map<String, Long> machines = new HashMap<>();
  private final Map<Long, String> slitBarcodes = new HashMap<>();
  private long sequence;
  private long packLine;
  private BffSimulation(BffOutlineWorld world, long seed) {
    this.world = world;
    random = new Random(seed);
  }

  public static Result generate(BffOutlineWorld world, int packs, long seed) throws Exception {
    if (packs < 12 || packs > 500) throw new IllegalArgumentException("packs must be 12–500");
    if (((Number) world.execute("batteryPacks.count()", true)).longValue() != 0)
      throw new IllegalArgumentException("Dataset is not empty; seeding never overwrites it");
    return world.batch(() -> new BffSimulation(world, seed).generate(packs, seed));
  }

  private static String fingerprint() {
    try (var input = BffSimulation.class.getResourceAsStream("BffSimulation.class")) {
      if (input == null) throw new IllegalStateException("Generator class bytes unavailable");
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(input.readAllBytes()));
    } catch (Exception failure) {
      throw new IllegalStateException("Cannot identify generator", failure);
    }
  }

  private static Map<String, Object> values(Object... values) {
    Map<String, Object> result = new LinkedHashMap<>();
    for (int index = 0; index < values.length; index += 2)
      result.put((String) values[index], values[index + 1]);
    return result;
  }

  private Result generate(int count, long seed) {
    List<Scenario> scenarios = new ArrayList<>();
    List<Scenario> pattern =
        List.of(
            new Scenario(1, true, true, false),
                new Scenario(1, false, true, false),
            new Scenario(1, true, false, false),
                new Scenario(0, true, true, false),
            new Scenario(2, false, true, true),
                new Scenario(2, false, true, false),
            new Scenario(2, false, false, true), new Scenario(0, false, false, false),
            new Scenario(3, false, true, false), new Scenario(3, false, false, false),
            new Scenario(1, false, false, false),
                new Scenario(0, true, false, false));
    for (int index = 0; index < count; index++) scenarios.add(pattern.get(index % pattern.size()));
    Collections.shuffle(scenarios, random);
    long factory =
        write(
            "Factory",
            BASE,
            values("factory_code", "SIM-F01", "factory_name", "模拟电池制造基地", "region_code", "SIM-CN"));
    long workshop =
        write(
            "Workshop",
            BASE,
            values(
                "factory_id",
                factory,
                "workshop_code",
                "SIM-CELL",
                "workshop_stage",
                "CELL_ASSEMBLY",
                "is_dry_room",
                1));
    long environment = write("DryRoomEnvironment", BASE + 4 * DAY, values("workshop_id", workshop));
    long[] lines = new long[2], equipment = new long[2];
    for (int route = 0; route < 2; route++) {
      String name = route == 0 ? "WINDING" : "STACKING";
      lines[route] =
          write(
              "ProductionLine",
              BASE,
              values(
                  "workshop_id",
                  workshop,
                  "line_code",
                  "SIM-L" + route,
                  "line_stage",
                  "CELL",
                  "assembly_route",
                  name));
      equipment[route] =
          write(
              "Equipment",
              BASE,
              values(
                  "production_line_id",
                  lines[route],
                  "equipment_code",
                  "SIM-E" + route,
                  "equipment_type",
                  name,
                  "health_status",
                  "RELEASED"));
    }
    long electrodeShop =
        write(
            "Workshop",
            BASE,
            values(
                "factory_id",
                factory,
                "workshop_code",
                "SIM-ELECTRODE",
                "workshop_stage",
                "ELECTRODE",
                "is_dry_room",
                false));
    long formationShop =
        write(
            "Workshop",
            BASE,
            values(
                "factory_id",
                factory,
                "workshop_code",
                "SIM-FORMATION",
                "workshop_stage",
                "FORMATION",
                "is_dry_room",
                false));
    long packShop =
        write(
            "Workshop",
            BASE,
            values(
                "factory_id",
                factory,
                "workshop_code",
                "SIM-PACK",
                "workshop_stage",
                "PACK",
                "is_dry_room",
                false));
    for (String stage :
        List.of(
            "MIXER",
            "COATER",
            "CALENDER",
            "SLITTER",
            "WELDER",
            "OVEN",
            "FILLER",
            "FORMATION",
            "GRADER",
            "PACK_ASSEMBLY",
            "PACK_EOL")) {
      long shop =
          Set.of("MIXER", "COATER", "CALENDER", "SLITTER").contains(stage)
              ? electrodeShop
              : Set.of("FORMATION", "GRADER").contains(stage)
                  ? formationShop
                  : stage.startsWith("PACK") ? packShop : workshop;
      long line =
          write(
              "ProductionLine",
              BASE,
              values("workshop_id", shop, "line_code", "SIM-" + stage, "line_stage", stage));
      long machine =
          write(
              "Equipment",
              BASE,
              values(
                  "production_line_id",
                  line,
                  "equipment_code",
                  "SIM-E-" + stage,
                  "equipment_type",
                  stage,
                  "health_status",
                  "RELEASED"));
      machines.put(stage, machine);
      if (stage.equals("PACK_ASSEMBLY")) packLine = line;
    }
    long supplier =
        write(
            "Supplier", BASE, values("supplier_code", "SIM-S01", "supplier_name", "虚拟供应商（非真实企业）"));
    String[] categories = {"LFP_CATHODE", "GRAPHITE_ANODE", "SEPARATOR", "ELECTROLYTE", "FOIL"};
    String[] qualities = {
      "LfpCathodeQuality",
      "GraphiteAnodeQuality",
      "SeparatorQuality",
      "ElectrolyteQuality",
      "CurrentCollectorFoilQuality"
    };
    double[] consumption = {0.98, 0.48, 5.0, 0.60, 0.20};
    long[][] lots = new long[4][5];
    for (int category = 0; category < categories.length; category++) {
      long spec =
          write(
              "MaterialSpec",
              BASE,
              values(
                  "material_code",
                  "SIM-M" + category,
                  "material_category",
                  categories[category],
                  "spec_version",
                  "POC-1",
                  "base_unit",
                  category == 2 ? "m2" : "kg",
                  "unit_consumption_per_cell",
                  consumption[category]));
      for (int group = 0; group < 4; group++) {
        lots[group][category] =
            write(
                "MaterialLot",
                BASE + DAY,
                values(
                    "supplier_id",
                    supplier,
                    "material_spec_id",
                    spec,
                    "internal_lot_no",
                    "ML-" + category + "-" + group,
                    "supplier_lot_no",
                    "SL-" + category + "-" + group,
                    "mfg_ts",
                    BASE,
                    "received_ts",
                    BASE + DAY,
                    "expire_ts",
                    BASE + 365 * DAY,
                    "iqc_status",
                    "PASS"));
        Map<String, Object> quality = values("material_lot_id", lots[group][category]);
        if (category == 0) quality.put("free_fe_ppm", group == 1 ? 105.0 : 25.0 + 5 * group);
        write(qualities[category], BASE + DAY, quality);
      }
    }
    long[][] workOrders = new long[4][2];
    int[][] quantities = new int[4][2];
    for (int index = 0; index < count; index++)
      quantities[scenarios.get(index).materialGroup()][index % 2] += 100;
    for (int group = 0; group < 4; group++)
      for (int route = 0; route < 2; route++) {
        if (quantities[group][route] == 0) continue;
        long order =
            write(
                "WorkOrder",
                BASE + 2 * DAY,
                values(
                    "production_line_id",
                    lines[route],
                    "work_order_no",
                    "WO-" + group + "-" + route,
                    "recipe_version",
                    "POC-LFP-1",
                    "bom_version_code",
                    "POC-BOM-1",
                    "start_ts",
                    BASE + 2 * DAY,
                    "planned_qty",
                    quantities[group][route],
                    "completed_qty",
                    quantities[group][route]));
        workOrders[group][route] = order;
      }
    long[] components = new long[4];
    String[] roles = {"BMS", "HV_CONNECTION", "THERMAL_MANAGEMENT", "STRUCTURE_SEAL"};
    for (int index = 0; index < 4; index++)
      components[index] =
          write(
              "PackComponentLot",
              BASE + DAY,
              values(
                  "component_type",
                  roles[index],
                  "lot_no",
                  "CL-" + index,
                  "part_number",
                  "CP-" + index,
                  "part_revision",
                  "R1",
                  "supplier_code",
                  "SIM-S02",
                  "supplier_batch",
                  "CS-" + index,
                  "iqc_result",
                  "PASS",
                  "data_origin",
                  "SIMULATED_BOM"));

    Map<String, Roll> rolls = new HashMap<>();
    List<String> serials = new ArrayList<>();
    for (int index = 0; index < count; index++) {
      Scenario scenario = scenarios.get(index);
      int route = index % 2;
      int group = scenario.materialGroup();
      String packSn = String.format("PACK-2026-%05d", index + 1);
      long pack =
          write(
              "BatteryPack",
              BASE + 11 * DAY,
              values(
                  "pack_sn",
                  packSn,
                  "pack_integration_type",
                  "CTP_PUBLIC_TEMPLATE",
                  "series_cell_count",
                  100,
                  "parallel_cell_count",
                  1,
                  "rated_energy_kwh",
                  48.0,
                  "nominal_pack_voltage_v",
                  320.0,
                  "pack_assembly_ts",
                  BASE + 11 * DAY,
                  "shipment_ts",
                  BASE + 13 * DAY,
                  "pack_status",
                  "IN_SERVICE",
                  "thermal_management_type",
                  "INTEGRATED_LIQUID_COOLING",
                  "bms_firmware_version",
                  index % 3 == 0 ? "POC-FW-2" : "POC-FW-1"));
      long packOrder =
          write(
              "WorkOrder",
              BASE + 11 * DAY,
              values(
                  "production_line_id",
                  packLine,
                  "work_order_no",
                  "PWO-" + (index + 1),
                  "recipe_version",
                  "POC-PACK-1",
                  "bom_version_code",
                  "POC-CTP-1",
                  "target_np_ratio",
                  null,
                  "planned_qty",
                  1,
                  "completed_qty",
                  1));
      write(
          "PackIdentityLink",
          BASE + 11 * DAY,
          values(
              "pack_id",
              pack,
              "source_system",
              "MES",
              "source_key",
              packSn,
              "valid_from",
              BASE + 11 * DAY));
      write(
          "PackIdentityLink",
          BASE + 20 * DAY,
          values(
              "pack_id",
              pack,
              "source_system",
              "BMS",
              "source_key",
              "BMS-" + (index + 1),
              "valid_from",
              BASE + 20 * DAY));
      boolean failure = scenario.hot() && ((scenario.materialGroup() == 1 && scenario.wet()) || scenario.shortFill());
      serials.add(packSn);
      write(
          "PackUsageProfile",
          BASE + 273 * DAY,
          values(
              "pack_id",
              pack,
              "service_days",
              250,
              "mileage_km",
              30000.0 + random.nextDouble() * 3000,
              "equivalent_full_cycles",
              180.0 + random.nextDouble() * 15,
              "estimated_pack_soh_pct",
              failure && !scenario.shortFill() ? 76.0 : 96.0,
              "max_cell_voltage_spread_mv",
              failure && !scenario.shortFill() ? 180.0 : 25.0,
              "max_temperature_spread_c",
              failure && scenario.shortFill() ? 16.0 : 3.5,
              "coolant_flow_l_min",
              failure && scenario.shortFill() ? 1.0 : 6.0,
              "high_temperature_hours",
              scenario.hot() ? 800.0 : 80.0,
              "cold_fast_charge_count",
              index % 5,
              "window_start",
              BASE + 150 * DAY,
              "window_end",
              BASE + 273 * DAY,
              "data_origin",
              "SIMULATED_FULL_WINDOW_SUMMARY; charge events are sampled, not a full"
                  + " reconstruction"));
      write(
          "PackAssemblyProcessRecord",
          BASE + 11 * DAY,
          values(
              "pack_id",
              pack,
              "equipment_id",
              machines.get("PACK_ASSEMBLY"),
              "work_order_id",
              packOrder,
              "work_order_no",
              "PWO-" + (index + 1),
              "line_code",
              "SIM-PACK_ASSEMBLY",
              "process_revision",
              "P1",
              "coolant_fill_vacuum_kpa",
              scenario.shortFill() ? -72.0 : -86.0,
              "coolant_fill_duration_s",
              scenario.shortFill() ? 60.0 : 150.0,
              "data_origin",
              "SIMULATED_MES"));
      write(
          "PackEndOfLineRecord",
          BASE + 11 * DAY + 3600000,
          values(
              "pack_id",
              pack,
              "equipment_id",
              machines.get("PACK_EOL"),
              "work_order_id",
              packOrder,
              "test_ts",
              BASE + 11 * DAY + 3600000,
              "insulation_resistance_mohm",
              800.0,
              "coolant_flow_l_min",
              scenario.shortFill() ? 2.3 : 6.2,
              "channel_mapping_pass",
              1,
              "eol_result",
              "PASS",
              "data_origin",
              "SIMULATED_EOL"));
      for (int component = 0; component < 4; component++)
        write(
            "PackMaterialConsumption",
            BASE + 11 * DAY,
            values(
                "pack_id",
                pack,
                "component_lot_id",
                components[component],
                "component_role",
                roles[component],
                "part_serial",
                packSn + "-C" + component,
                "quantity",
                1.0));
      for (int event = 0; event < 3; event++)
        write(
            "PackChargeEvent",
            BASE + (180 + event * 20) * DAY,
            values(
                "pack_id",
                pack,
                "event_ts",
                BASE + (180 + event * 20) * DAY,
                "start_soc_pct",
                20.0,
                "end_soc_pct",
                80.0,
                "peak_current_a",
                120.0,
                "peak_pack_voltage_v",
                350.0,
                "max_cell_voltage_v",
                3.55,
                "max_temperature_spread_c",
                3.5,
                "data_origin",
                "SIMULATED_SAMPLED_EVENT"));
      if (failure || index % 5 == 0)
        write(
            "PackRecallCase",
            BASE + 280 * DAY,
            values(
                "pack_id",
                pack,
                "case_code",
                "RETURN-" + (index + 1),
                "failure_symptom_code",
                failure
                    ? (scenario.shortFill() ? "THERMAL_ANOMALY" : "CAPACITY_SELF_DISCHARGE")
                    : "REVIEW_RETURN"));
      if (failure)
        write(
            "PackAlarmRecord",
            BASE + 274 * DAY,
            values(
                "pack_id",
                pack,
                "alarm_code",
                scenario.shortFill() ? "PACK_TEMP_SPREAD" : "PACK_VOLTAGE_SPREAD",
                "severity",
                2,
                "alarm_ts",
                BASE + 274 * DAY,
                "max_voltage_spread_mv",
                scenario.shortFill() ? 25.0 : 180.0,
                "data_origin",
                "SIMULATED_BMS"));

      String rollKey = group + ":" + route;
      Roll roll = rolls.get(rollKey);
      if (roll == null || roll.used() >= 200)
        roll = roll(workOrders[group][route], equipment[route], environment);
      for (int position = 0; position < 100; position++) {
        long at = BASE + 4 * DAY + (index * 100L + position) * 1000;
        String cellSn = packSn + "-CELL-" + String.format("%03d", position + 1);
        long cell =
            write(
                "BatteryCell",
                at,
                values(
                    "pack_id",
                    pack,
                    "cell_sn",
                    cellSn,
                    "cell_index_in_pack",
                    position + 1,
                    "module_slot_code",
                    "CTP-" + (position + 1),
                    "product_model_code",
                    "SIM-LFP150",
                    "chemistry_system",
                    "LFP",
                    "assembly_route",
                    route == 0 ? "WINDING" : "STACKING",
                    "rated_capacity_ah",
                    150.0,
                    "nominal_voltage_v",
                    3.2,
                    "manufacturing_ts",
                    at,
                    "production_line_code",
                    "SIM-L" + route,
                    "lifecycle_state",
                    "IN_VEHICLE"));
        write(
            "PackCellBinding",
            BASE + 11 * DAY,
            values(
                "pack_id",
                pack,
                "cell_id",
                cell,
                "position_code",
                "CTP-" + (position + 1),
                "valid_from",
                BASE + 11 * DAY));
        write(
            "IdentityLink",
            at,
            values(
                "cell_id",
                cell,
                "source_domain",
                "PROCESS",
                "source_system_code",
                "MES",
                "external_key_type",
                "CELL_BARCODE",
                "external_key_value",
                cellSn,
                "link_method",
                "DIRECT_BARCODE",
                "confidence_score",
                1.0,
                "splice_boundary_distance_m",
                null,
                "valid_from_ts",
                at));
        int lane = (roll.used() + position) % 5;
        double startMeter = ((roll.used() + position) / 5) * 12.0;
        for (long slit : new long[] {roll.cathode()[lane], roll.anode()[lane]})
          write(
              "IdentityLink",
              at,
              values(
                  "cell_id",
                  cell,
                  "source_domain",
                  "PROCESS",
                  "source_system_code",
                  "MES",
                  "external_key_type",
                  "MOTHER_ROLL_SEGMENT",
                  "external_key_value",
                  slitBarcodes.get(slit) + ":" + startMeter + "-" + (startMeter + 12.0),
                  "link_method",
                  "ROLL_METER_SPLICE",
                  "confidence_score",
                  1.0,
                  "splice_boundary_distance_m",
                  null,
                  "valid_from_ts",
                  at));
        for (int category = 0; category < categories.length; category++)
          write(
              "MaterialConsumption",
              at,
              values(
                  "cell_id",
                  cell,
                  "material_lot_id",
                  lots[group][category],
                  "work_order_id",
                  roll.workOrder(),
                  "consumption_stage",
                  category == 3 ? "FILLING" : "ELECTRODE_ASSEMBLY",
                  "scan_bind_ts",
                  at,
                  "consumed_qty",
                  consumption[category]));
        if (route == 0)
          write(
              "WindingProcessRecord",
              at,
              values(
                  "cell_id",
                  cell,
                  "equipment_id",
                  roll.equipment(),
                  "dry_room_env_id",
                  roll.environment(),
                  "cathode_slit_id",
                  roll.cathode()[(roll.used() + position) % 5],
                  "anode_slit_id",
                  roll.anode()[(roll.used() + position) % 5],
                  "winding_ts",
                  at,
                  "cathode_start_meter",
                  ((roll.used() + position) / 5) * 12.0,
                  "anode_start_meter",
                  ((roll.used() + position) / 5) * 12.0,
                  "process_result",
                  "PASS"));
        else
          write(
              "StackingProcessRecord",
              at,
              values(
                  "cell_id",
                  cell,
                  "equipment_id",
                  roll.equipment(),
                  "dry_room_env_id",
                  roll.environment(),
                  "cathode_notched_id",
                  roll.cathode()[(roll.used() + position) % 5],
                  "anode_notched_id",
                  roll.anode()[(roll.used() + position) % 5],
                  "stacking_ts",
                  at,
                  "process_result",
                  "PASS"));
        write(
            "TabAndCaseWeldRecord",
            at + 3600000,
            values("cell_id", cell, "equipment_id", machines.get("WELDER")));
        double injection = 600.0;
        write(
            "BakingFillingRecord",
            at + DAY,
            values(
                "cell_id",
                cell,
                "bake_equipment_id",
                machines.get("OVEN"),
                "fill_equipment_id",
                machines.get("FILLER"),
                "dry_room_env_id",
                roll.environment(),
                "bake_start_ts",
                at + 3600000,
                "filling_ts",
                at + DAY,
                "kf_moisture_cathode_ppm",
                (scenario.wet() ? 200.0 : 100.0) + random.nextDouble() * 8,
                "first_fill_mass_g",
                injection * 0.9,
                "second_fill_mass_g",
                injection * 0.1,
                "total_injection_mass_g",
                injection,
                "electrolyte_retention_g_ah",
                (injection - 4.6) / 150));
        write(
            "FormationAgingRecord",
            at + 2 * DAY,
            values(
                "cell_id",
                cell,
                "equipment_id",
                machines.get("FORMATION"),
                "formation_start_ts",
                at + 2 * DAY,
                "degas_mass_loss_g",
                4.6,
                "formation_capacity_ah",
                150.0,
                "ocv1_ts",
                at + 3 * DAY,
                "ocv2_ts",
                at + 4 * DAY,
                "aging_judge_result",
                "PASS"));
        write(
            "GradingEndOfLineRecord",
            at + 5 * DAY,
            values(
                "cell_id",
                cell,
                "equipment_id",
                machines.get("GRADER"),
                "eol_ts",
                at + 5 * DAY,
                "discharge_capacity_ah",
                150.0,
                "discharge_energy_wh",
                480.0,
                "retained_electrolyte_g",
                595.4,
                "capacity_grade",
                "A"));
        write(
            "PackAssemblyRecord",
            BASE + 11 * DAY,
            values(
                "cell_id",
                cell,
                "pack_id",
                pack,
                "equipment_id",
                machines.get("PACK_ASSEMBLY"),
                "assembly_ts",
                BASE + 11 * DAY,
                "eol_result",
                "PASS"));
        boolean observedAnomaly = failure && !scenario.shortFill() && position < 2;
        write(
            "CellUsageProfile",
            BASE + 273 * DAY,
            values("cell_id", cell, "max_voltage_diff_mv", observedAnomaly ? 180.0 : 20.0));
        if (observedAnomaly)
          write(
              "CellTeardownRecord",
              BASE + 283 * DAY,
              values(
                  "cell_id",
                  cell,
                  "case_code",
                  "TD-" + (index + 1) + "-" + position,
                  "inspection_ts",
                  BASE + 283 * DAY,
                  "measured_residual_capacity_ah",
                  114.0,
                  "measured_self_discharge_k_mv_h",
                  0.5,
                  "teardown_summary_zh",
                  "模拟复测显示容量下降与自放电升高；具体原因待探索"));
      }
      rolls.put(rollKey, roll.consume());
    }
    return new Result(
        "public-ctp-observations-2", fingerprint(), seed, count, count * 100, List.copyOf(serials));
  }

  private Roll roll(long order, long machine, long environment) {
    long[][] slits = new long[2][5];
    for (int polarity = 0; polarity < 2; polarity++) {
      String name = polarity == 0 ? "CATHODE" : "ANODE";
      long slurry =
          write(
              "SlurryMixingRecord",
              BASE + 2 * DAY,
              values(
                  "work_order_id",
                  order,
                  "equipment_id",
                  machines.get("MIXER"),
                  "batch_mass_kg",
                  1000.0 * 1.0 * 2 * (polarity == 0 ? 0.21 : 0.101) / (polarity == 0 ? 0.65 : 0.50),
                  "solid_content_pct",
                  polarity == 0 ? 65.0 : 50.0,
                  "batch_no",
                  "SLURRY-" + (++sequence),
                  "polarity",
                  name,
                  "mix_start_ts",
                  BASE + 2 * DAY,
                  "judge_result",
                  "PASS"));
      long coating =
          write(
              "CoatingRecord",
              BASE + 2 * DAY,
              values(
                  "slurry_batch_id",
                  slurry,
                  "work_order_id",
                  order,
                  "equipment_id",
                  machines.get("COATER"),
                  "roll_no",
                  "ROLL-" + sequence,
                  "polarity",
                  name,
                  "coat_start_ts",
                  BASE + 2 * DAY,
                  "coat_end_ts",
                  BASE + 2 * DAY + 3600000,
                  "roll_length_m",
                  1000.0,
                  "coating_width_mm",
                  1000.0,
                  "areal_density_a_mg_cm2",
                  polarity == 0 ? 21.0 : 10.1,
                  "areal_density_b_mg_cm2",
                  polarity == 0 ? 21.0 : 10.1));
      long calender =
          write(
              "CalenderingRecord",
              BASE + 3 * DAY,
              values(
                  "coating_roll_id",
                  coating,
                  "equipment_id",
                  machines.get("CALENDER"),
                  "compaction_density_g_cm3",
                  polarity == 0 ? 2.48 : 1.62));
      for (int lane = 0; lane < 5; lane++) {
        String barcode = "SLIT-" + sequence + "-" + lane;
        slits[polarity][lane] =
            write(
                "SlittingNotchingRecord",
                BASE + 3 * DAY,
                values(
                    "calendered_roll_id",
                    calender,
                    "equipment_id",
                    machines.get("SLITTER"),
                    "slit_unit_barcode",
                    barcode,
                    "lane_index",
                    lane + 1,
                    "is_edge_lane",
                    lane == 0 || lane == 4 ? 1 : 0,
                    "polarity",
                    name,
                    "start_meter_in_parent",
                    0.0,
                    "end_meter_in_parent",
                    1000.0,
                    "slit_width_mm",
                    200.0));
        slitBarcodes.put(slits[polarity][lane], barcode);
      }
    }
    return new Roll(slits[0], slits[1], order, machine, environment, 0);
  }

  private long write(String entity, long at, Map<String, Object> overrides) {
    Map<String, Object> row = new LinkedHashMap<>();
    for (AttributeSpec attribute : world.dictionary().attributesForEntity(entity)) {
      Double target = attribute.targetValue();
      if (!attribute.isNumeric()
          || attribute.outlinePrimitiveType().equals("Long")
          || target == null) continue;
      if (attribute.outlinePrimitiveType().equals("Int"))
        row.put(attribute.attribute(), Math.round(target));
      else row.put(attribute.attribute(), target);
    }
    row.putAll(overrides);
    row.entrySet().removeIf(entry -> entry.getValue() == null);
    row.put("record_ts", at);
    row.put("source_record", "SIM/" + entity + "/" + (++sequence));
    try {
      return world.create(entity, row);
    } catch (Exception failure) {
      throw new IllegalStateException("Outline simulation failed for " + entity, failure);
    }
  }

  public record Result(
      String generatorVersion,
      String generatorSha256,
      long seed,
      int packs,
      int cells,
      List<String> packSerials) {}

  private record Scenario(
      int materialGroup, boolean wet, boolean hot, boolean shortFill) {}

  private record Roll(
      long[] cathode, long[] anode, long workOrder, long equipment, long environment, int used) {
    Roll consume() {
      return new Roll(cathode, anode, workOrder, equipment, environment, used + 100);
    }
  }
}
