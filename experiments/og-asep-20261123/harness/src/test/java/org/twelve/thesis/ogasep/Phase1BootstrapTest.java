package org.twelve.thesis.ogasep;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.twelve.entitir.bff.schema.BffDictionaryLoader;
import org.twelve.entitir.bff.schema.BffEntityTopology;
import org.twelve.entitir.bff.server.BffOutlineWorld;
import org.twelve.entitir.bff.sim.BffSimulation;
import org.twelve.entitir.ontology.analysis.AnalysisProfile;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.vector.TextEmbedder;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class Phase1BootstrapTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Path BATTERY_DICT_DIR = Path.of("src/main/resources/battery");
    private static final Path KNOWLEDGE_DEFS = Path.of("src/main/resources/ontology-rag/knowledge-world-definitions.json");

    @Test
    void batteryForecastWorldCompilesSeedsAndQueriesCleanly(@TempDir Path tempDir) throws Exception {
        BffDictionaryLoader dict = new BffDictionaryLoader(BATTERY_DICT_DIR);
        assertThat(BffEntityTopology.allEntities()).hasSize(50);
        assertThat(dict.allAttributes()).hasSize(755);

        Path dbPath = tempDir.resolve("battery-bootstrap.db");
        try (BffOutlineWorld bw = new BffOutlineWorld(dbPath, dict)) {
            BffSimulation.Result seeded = BffSimulation.generate(bw, 12, 42L);
            assertThat(((Number) bw.execute("batteryPacks.count()", true)).longValue()).isEqualTo(12L);
            assertThat(((Number) bw.execute("batteryCells.count()", true)).longValue()).isEqualTo(1200L);
            assertThat(seeded.packs()).isEqualTo(12);

            var targets = AnalysisProfile.targets(bw.world().schemas().values().stream()
                    .map(s -> s.entityType()).toList()); // sanity check AnalysisProfile API
            assertThat(bw.world().schemas()).hasSize(50);
        }
    }

    @Test
    void ontologyRagNativeVectorWorldCompilesAndRunsNearest() throws Exception {
        JsonNode root = JSON.readTree(KNOWLEDGE_DEFS.toFile());
        List<String> defs = new ArrayList<>();
        for (JsonNode n : root) {
            defs.add(JSON.writeValueAsString(n));
        }
        assertThat(defs).hasSize(8);

        TextEmbedder deterministic = new TextEmbedder() {
            @Override public String model() { return "thesis-fixture-embed-v1"; }
            @Override public int dims() { return 4; }
            @Override public float[] embed(String text) {
                String t = text == null ? "" : text.toLowerCase();
                if (t.contains("asterpump")) return new float[]{1f, 0f, 0f, 0f};
                if (t.contains("relaycedar")) return new float[]{0f, 1f, 0f, 0f};
                return new float[]{0f, 0f, 1f, 0f};
            }
        };

        try (SQLiteRepository repo = SQLiteRepository.inMemory()) {
            OntologyWorld world = OntologyWorld.builder()
                    .definitions(defs)
                    .repository(repo)
                    .eventBus(new InMemoryEventBus())
                    .textEmbedder(deterministic)
                    .withStandardActions()
                    .build();

            assertThat(world.schemas()).hasSize(8);
            assertThat(world.schemas().get("Chunk").isVectorColumn("vector")).isTrue();
            world.eval("""
                    let sp = knowledgeSpaces.create({iri="urn:space:s1", name="TestSpace"});
                    let d1 = documents.create({iri="urn:doc:d1", title="Pump Spec", source_id="doc-1", generation="g1", space_id=sp.id});
                    let dv1 = documentVersions.create({iri="urn:ver:v1", source_fingerprint="fp1", generation="g1", document_id=d1.id});
                    let ch1 = chapters.create({iri="urn:chap:c1", title="Intro", sequence=1, level=1, generation="g1", document_version_id=dv1.id});
                    let k1 = chunks.create({iri="urn:chunk:k1", source_id="k1", source_document_id="doc-1", generation="g1", content_hash="h1", text="AsterPump safety valve threshold", embedding_model="thesis-fixture-embed-v1", embedding_revision="r1", dimensions=4, document_version_id=dv1.id, chapter_id=ch1.id});
                    let k2 = chunks.create({iri="urn:chunk:k2", source_id="k2", source_document_id="doc-1", generation="g1", content_hash="h2", text="RelayCedar thermal guide", embedding_model="thesis-fixture-embed-v1", embedding_revision="r1", dimensions=4, document_version_id=dv1.id, chapter_id=ch1.id});
                    k1.id
                    """);
            Object topIds = world.eval(
                    "chunks.filter(c -> c.generation == \"g1\").nearest(c -> c.vector)(\"AsterPump\").take(1).map(c -> c.source_id).to_list()"
            ).toJava();
            assertThat(topIds).isEqualTo(List.of("k1"));
            Object docTitles = world.eval(
                    "chunks.filter(c -> c.generation == \"g1\").nearest(c -> c.vector)(\"AsterPump\").take(1).map(c -> c.document_version().document().title).to_list()"
            ).toJava();
            assertThat(docTitles).isEqualTo(List.of("Pump Spec"));
        }
    }
}
