package org.twelve.entitir.bff.schema;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.twelve.entitir.bff.model.EntityTopologySpec;

/** Authoritative registry of the battery ontology entities and their foreign-key edges. */
public final class BffEntityTopology {

  private static final List<EntityTopologySpec> ENTITIES =
      List.of(
          // ── 1. Core Identity & Traceability Domain (3 entities) ───────────────
          new EntityTopologySpec(
              "core",
              "BatteryPack",
              "BatteryPacks",
              "电池包总成",
              "业务中心：CTP电池包总成、包级召回及三域证据枢纽",
              Map.of()),
          new EntityTopologySpec(
              "core",
              "BatteryCell",
              "BatteryCells",
              "动力电芯(一块电池)",
              "包内下钻对象：LFP 150Ah方形铝壳电芯主档案(支持WINDING卷绕与STACKING叠片双路线)",
              orderedEdges("pack", "BatteryPack")),
          new EntityTopologySpec(
              "core",
              "IdentityLink",
              "IdentityLinks",
              "跨系统异构标识映射",
              "缝合BMS槽位/化成托盘/裸电芯/分切子卷米数段/母卷/浆料罐/来料批次的血缘桥梁",
              orderedEdges("cell", "BatteryCell")),
          new EntityTopologySpec(
              "core",
              "PackCellBinding",
              "PackCellBindings",
              "时态装配绑定",
              "包与电芯通道的有效期绑定；历史调查使用事件时点",
              orderedEdges("pack", "BatteryPack", "cell", "BatteryCell")),
          new EntityTopologySpec(
              "core",
              "PackIdentityLink",
              "PackIdentityLinks",
              "包跨系统身份",
              "源系统包号与规范包的有效期映射",
              orderedEdges("pack", "BatteryPack")),

          // ── 2. Manufacturing Process Domain (18 entities) ─────────────────────
          new EntityTopologySpec(
              "process", "Factory", "Factories", "制造基地", "电芯与PACK生产制造基地主数据", Map.of()),
          new EntityTopologySpec(
              "process",
              "Workshop",
              "Workshops",
              "生产车间",
              "匀浆/涂布/辊分/装配/化成车间洁净度与温湿度基准",
              orderedEdges("factory", "Factory")),
          new EntityTopologySpec(
              "process",
              "ProductionLine",
              "ProductionLines",
              "生产产线",
              "支持高速卷绕或Z字热复合叠片的电芯生产产线",
              orderedEdges("workshop", "Workshop")),
          new EntityTopologySpec(
              "process",
              "Equipment",
              "Equipments",
              "核心生产设备机台",
              "搅拌机/涂布机/辊压机/分切机/卷绕机/叠片机/激光焊机/烘箱/化成柜台账",
              orderedEdges("production_line", "ProductionLine")),
          new EntityTopologySpec(
              "process",
              "EquipmentEvent",
              "EquipmentEvents",
              "机台维保与漂移事件",
              "设备报警、切刀更换、视觉光源校准、密封圈老化与参数漂移记录",
              orderedEdges("equipment", "Equipment")),
          new EntityTopologySpec(
              "process",
              "DryRoomEnvironment",
              "DryRoomEnvironments",
              "干燥房露点与环境监测",
              "车间露点温度(USL -40℃)、环境温湿度与悬浮粒子监测记录",
              orderedEdges("workshop", "Workshop")),
          new EntityTopologySpec(
              "process",
              "WorkOrder",
              "WorkOrders",
              "生产工单",
              "MES电芯生产工单、工艺路线与首件检验放行状态",
              orderedEdges("production_line", "ProductionLine")),
          new EntityTopologySpec(
              "process",
              "SlurryMixingRecord",
              "SlurryMixingRecords",
              "匀浆工序记录",
              "正负极双行星真空搅拌固含量、粘度、24h沉降、赫格曼细度、除磁与果冻颗粒记录",
              orderedEdges(
                  "work_order",
                  "WorkOrder",
                  "equipment",
                  "Equipment",
                  "dry_room_env",
                  "DryRoomEnvironment")),
          new EntityTopologySpec(
              "process",
              "CoatingRecord",
              "CoatingRecords",
              "涂布与烘干工序记录",
              "狭缝挤压双面涂布面密度、COV、厚边、削薄区宽度、六温区烘箱温度与CCD露箔记录",
              orderedEdges(
                  "slurry_batch",
                  "SlurryMixingRecord",
                  "work_order",
                  "WorkOrder",
                  "equipment",
                  "Equipment")),
          new EntityTopologySpec(
              "process",
              "CalenderingRecord",
              "CalenderingRecords",
              "辊压工序记录",
              "极片压实密度(LFP 2.48/石墨1.62)、厚度反弹、延展率、浪边与轧辊累计磨损记录",
              orderedEdges("coating_roll", "CoatingRecord", "equipment", "Equipment")),
          new EntityTopologySpec(
              "process",
              "SlittingNotchingRecord",
              "SlittingNotchingRecords",
              "分切与激光模切记录",
              "极片分切子卷与五金/激光模切纵向毛刺、横向毛刺、切刀里程、V角裂纹与除尘负压记录",
              orderedEdges("calendered_roll", "CalenderingRecord", "equipment", "Equipment")),
          new EntityTopologySpec(
              "process",
              "WindingProcessRecord",
              "WindingProcessRecords",
              "卷绕工序记录(WINDING路线)",
              "高速卷绕张力、线速度、X-Ray四角Overhang负极包覆正极余量、Hi-Pot漏电流与热压整形记录",
              orderedEdges(
                  "cell",
                  "BatteryCell",
                  "cathode_slit",
                  "SlittingNotchingRecord",
                  "anode_slit",
                  "SlittingNotchingRecord",
                  "equipment",
                  "Equipment",
                  "dry_room_env",
                  "DryRoomEnvironment")),
          new EntityTopologySpec(
              "process",
              "StackingProcessRecord",
              "StackingProcessRecords",
              "叠片工序记录(STACKING路线)",
              "Z字热复合叠片速度、CCD四角对齐偏差、四边Overhang余量、隔膜折角与热压短路测试记录",
              orderedEdges(
                  "cell",
                  "BatteryCell",
                  "cathode_notched",
                  "SlittingNotchingRecord",
                  "anode_notched",
                  "SlittingNotchingRecord",
                  "equipment",
                  "Equipment",
                  "dry_room_env",
                  "DryRoomEnvironment")),
          new EntityTopologySpec(
              "process",
              "TabAndCaseWeldRecord",
              "TabAndCaseWeldRecords",
              "极耳超声焊与顶盖激光焊记录",
              "极耳超声波预焊能量/拉力/内阻、转接片激光焊、入壳推力、顶盖满焊OCT熔深与前氦检漏率记录",
              orderedEdges("cell", "BatteryCell", "equipment", "Equipment")),
          new EntityTopologySpec(
              "process",
              "BakingFillingRecord",
              "BakingFillingRecords",
              "真空烘烤与注液浸润记录",
              "极芯真空烘烤温度/真空度/压升率、卡尔费休正负极水分ppm、一二次注液保液系数与静置浸润记录",
              orderedEdges(
                  "cell",
                  "BatteryCell",
                  "bake_equipment",
                  "Equipment",
                  "fill_equipment",
                  "Equipment",
                  "dry_room_env",
                  "DryRoomEnvironment")),
          new EntityTopologySpec(
              "process",
              "FormationAgingRecord",
              "FormationAgingRecords",
              "负压化成与高温老炼记录",
              "负压化成充入容量、除气失重、高温/常温老炼及LFP 20%SOC斜坡区OCV1/OCV2自放电K值记录",
              orderedEdges("cell", "BatteryCell", "equipment", "Equipment")),
          new EntityTopologySpec(
              "process",
              "GradingEndOfLineRecord",
              "GradingEndOfLineRecords",
              "分容与EOL终检记录",
              "密封钉焊接终氦检、0.5C分容放电容量、首效、50%/20%SOC直流内阻DCR、ACIR、厚度平面度与特采放行记录",
              orderedEdges("cell", "BatteryCell", "equipment", "Equipment")),
          new EntityTopologySpec(
              "process",
              "PackAssemblyRecord",
              "PackAssemblyRecords",
              "PACK成组与汇流排焊接记录",
              "CTP成组堆叠预紧力、结构导热胶厚度、汇流排巴片激光焊熔深、回路接触电阻与气密绝缘测试记录",
              orderedEdges("cell", "BatteryCell", "pack", "BatteryPack", "equipment", "Equipment")),

          // ── 3. BOM Material Domain (10 entities) ──────────────────────────────
          new EntityTopologySpec(
              "bom",
              "Supplier",
              "Suppliers",
              "原材料供应商",
              "正负极活性材料、隔膜、电解液、集流体与结构件供应商资质与VDA审核评分",
              Map.of()),
          new EntityTopologySpec(
              "bom",
              "MaterialSpec",
              "MaterialSpecs",
              "物料技术规格",
              "物料编码、类别、单电芯标准定额耗用与保质期定义",
              Map.of()),
          new EntityTopologySpec(
              "bom",
              "MaterialLot",
              "MaterialLots",
              "原材料来料批次",
              "内部批次号、供应商批号、仓储天数、开封暴露时长与IQC放行状态",
              orderedEdges("supplier", "Supplier", "material_spec", "MaterialSpec")),
          new EntityTopologySpec(
              "bom",
              "MaterialConsumption",
              "MaterialConsumptions",
              "单电芯原材料投料绑定",
              "将每颗BatteryCell与匀浆/涂布/装配/注液耗用的具体MaterialLot关联的投料记录",
              orderedEdges(
                  "cell", "BatteryCell", "material_lot", "MaterialLot", "work_order", "WorkOrder")),
          new EntityTopologySpec(
              "bom",
              "LfpCathodeQuality",
              "LfpCathodeQualities",
              "LFP磷酸铁锂正极粉IQC质检",
              "LFP粒度D50/Dmax、比表BET、3T粉末压实密度、碳包覆量%、粉末电阻率、水分、磁性杂质ppb、游离铁ppm与扣电0.1C/1C克容量",
              orderedEdges("material_lot", "MaterialLot")),
          new EntityTopologySpec(
              "bom",
              "GraphiteAnodeQuality",
              "GraphiteAnodeQualities",
              "人造石墨负极粉IQC质检",
              "石墨粒度、BET、振实密度、X射线石墨化度%、OI取向指数、可逆比容量、首效与磁性铁杂质",
              orderedEdges("material_lot", "MaterialLot")),
          new EntityTopologySpec(
              "bom",
              "SeparatorQuality",
              "SeparatorQualities",
              "陶瓷涂覆隔膜IQC质检",
              "9μm基膜与陶瓷涂覆厚度、孔隙率、Gurley透气度、穿刺强度、130℃/150℃热收缩率、涂覆水分与针孔数",
              orderedEdges("material_lot", "MaterialLot")),
          new EntityTopologySpec(
              "bom",
              "ElectrolyteQuality",
              "ElectrolyteQualities",
              "LiPF6动力电解液IQC质检",
              "电解液水分ppm、游离酸HF ppm、25℃/-20℃电导率、VC/FEC/DTD成膜添加剂与LiFSI新型锂盐含量",
              orderedEdges("material_lot", "MaterialLot")),
          new EntityTopologySpec(
              "bom",
              "CurrentCollectorFoilQuality",
              "CurrentCollectorFoilQualities",
              "涂炭铝箔与铜箔IQC质检",
              "涂炭铝箔与电解铜箔厚度、底涂厚度、抗拉强度、延伸率、表面达因值、分切毛刺与碳层剥离力",
              orderedEdges("material_lot", "MaterialLot")),
          new EntityTopologySpec(
              "bom",
              "AuxiliaryAndStructuralQuality",
              "AuxiliaryAndStructuralQualities",
              "导电粘结辅材与壳盖结构件质检",
              "CNT导电剂残铁、PVDF分子量、铝壳壁厚、防爆阀爆破压、极耳焊印区粗糙度与密封圈压缩永久变形率",
              orderedEdges("material_lot", "MaterialLot")),

          // ── 4. Vehicle Usage Domain (4 entities) ──────────────────────────────
          new EntityTopologySpec(
              "usage",
              "CellUsageProfile",
              "CellUsageProfiles",
              "电芯全生命周期工况画像",
              "挂载于BatteryCell的累计里程、EFC循环数、10%→80%快充次数、充至60%即停次数、连续未100%满充校准天数、低温快充/能量回收次数、高温运行时长与最大压差",
              orderedEdges("cell", "BatteryCell")),
          new EntityTopologySpec(
              "usage",
              "CellUsageMonthly",
              "CellUsageMonthlies",
              "电芯月度工况与健康度序列",
              "按月聚合的充电区间分布、月均/峰值充放电倍率、温度极值、月末SOH/DCIR、静置自放电率与均衡时长",
              orderedEdges("cell", "BatteryCell")),
          new EntityTopologySpec(
              "usage",
              "ChargeEventRecord",
              "ChargeEventRecords",
              "单次关键充电事件记录",
              "快充/超充/60%浅充/满充校准事件的起止SOC、峰值倍率、环境温度、低温预热状态与末端最高单体电压",
              orderedEdges("cell", "BatteryCell")),
          new EntityTopologySpec(
              "usage",
              "BmsAlarmRecord",
              "BmsAlarmRecords",
              "BMS故障告警与冻结帧记录",
              "压差过大、单体过压/欠压、自放电异常、温升过快、绝缘过低告警及发生瞬间冻结帧电压温度",
              orderedEdges("cell", "BatteryCell")),

          // ── 5. Subordinate Teardown Evidence in Manufacturing Domain (1 entity)
          // ────────────────────
          new EntityTopologySpec(
              "process",
              "CellTeardownRecord",
              "CellTeardownRecords",
              "电芯检验与拆解证据",
              "召回失效症状、实测残余容量/SOH/DCIR/20%SOC"
                  + " K值/鼓包膨胀量、穿刺气压与H2/CO2比、负极析锂等级、正极脱膜、隔膜缺陷、干液黑斑、负极ICP铁沉积量ppm与Overhang越界标志",
              orderedEdges("cell", "BatteryCell")),

          // Pack-centered business-domain extensions.
          new EntityTopologySpec(
              "usage",
              "PackRecallCase",
              "PackRecallCases",
              "PackRecallCase",
              "包中心三域直接观测与血缘",
              orderedEdges("pack", "BatteryPack")),
          new EntityTopologySpec(
              "usage",
              "PackUsageProfile",
              "PackUsageProfiles",
              "PackUsageProfile",
              "包中心三域直接观测与血缘",
              orderedEdges("pack", "BatteryPack")),
          new EntityTopologySpec(
              "usage",
              "PackChargeEvent",
              "PackChargeEvents",
              "PackChargeEvent",
              "包中心三域直接观测与血缘",
              orderedEdges("pack", "BatteryPack")),
          new EntityTopologySpec(
              "usage",
              "PackAlarmRecord",
              "PackAlarmRecords",
              "PackAlarmRecord",
              "包中心三域直接观测与血缘",
              orderedEdges("pack", "BatteryPack")),
          new EntityTopologySpec(
              "bom",
              "PackComponentLot",
              "PackComponentLots",
              "PackComponentLot",
              "包中心三域直接观测与血缘",
              Map.of()),
          new EntityTopologySpec(
              "bom",
              "PackMaterialConsumption",
              "PackMaterialConsumptions",
              "PackMaterialConsumption",
              "包中心三域直接观测与血缘",
              orderedEdges("pack", "BatteryPack", "component_lot", "PackComponentLot")),
          new EntityTopologySpec(
              "process",
              "PackAssemblyProcessRecord",
              "PackAssemblyProcessRecords",
              "PackAssemblyProcessRecord",
              "包中心三域直接观测与血缘",
              orderedEdges(
                  "pack", "BatteryPack", "equipment", "Equipment", "work_order", "WorkOrder")),
          new EntityTopologySpec(
              "process",
              "PackEndOfLineRecord",
              "PackEndOfLineRecords",
              "PackEndOfLineRecord",
              "包中心三域直接观测与血缘",
              orderedEdges(
                  "pack", "BatteryPack", "equipment", "Equipment", "work_order", "WorkOrder")),
          // ── 6. Static Knowledge Graph Domain (4 entities) ─────────────────────
          new EntityTopologySpec(
              "knowledge",
              "AttributeMetadata",
              "AttributeMetadatas",
              "可选属性工程元数据",
              "可选一般属性语义；当前工具直接读取受版本控制的机器字典，不预置案例答案",
              Map.of()),
          new EntityTopologySpec(
              "knowledge",
              "FailureModeDef",
              "FailureModeDefs",
              "标准召回失效现象定义",
              "容量跳水、高自放电、产气鼓包、内阻暴增、热/绝缘异常五大失效模式定义",
              Map.of()),
          new EntityTopologySpec(
              "knowledge",
              "FailureMechanismDef",
              "FailureMechanismDefs",
              "LFP物理化学失效机理定义",
              "可选一般电化学与机械失效知识，不绑定特定黑包或自动诊断",
              Map.of()),
          new EntityTopologySpec(
              "knowledge",
              "MechanismInfluence",
              "MechanismInfluences",
              "可选一般属性与机理参考关系",
              "一般参考关系；默认不导入权重，不由服务生成失效因子",
              orderedEdges(
                  "mechanism", "FailureMechanismDef", "attribute_meta", "AttributeMetadata")));

  private static final Map<String, EntityTopologySpec> BY_NAME;
  private static final Map<String, String> DOMAIN_BY_ENTITY;

  static {
    Map<String, EntityTopologySpec> byName = new LinkedHashMap<>();
    Map<String, String> domainMap = new LinkedHashMap<>();
    for (EntityTopologySpec spec : ENTITIES) {
      byName.put(spec.entityName(), spec);
      domainMap.put(spec.entityName(), spec.domain());
    }
    BY_NAME = Collections.unmodifiableMap(byName);
    DOMAIN_BY_ENTITY = Collections.unmodifiableMap(domainMap);
  }

  private BffEntityTopology() {}

  public static List<EntityTopologySpec> allEntities() {
    return ENTITIES;
  }

  public static EntityTopologySpec findEntity(String entityName) {
    return BY_NAME.get(entityName);
  }

  public static Map<String, String> domainByEntityMap() {
    return DOMAIN_BY_ENTITY;
  }

  private static Map<String, String> orderedEdges(String... kv) {
    Map<String, String> map = new LinkedHashMap<>();
    for (int i = 0; i < kv.length; i += 2) {
      map.put(kv[i], kv[i + 1]);
    }
    return Collections.unmodifiableMap(map);
  }
}
