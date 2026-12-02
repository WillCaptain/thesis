import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.twelve.entitir.ontology.Entitir;
import org.twelve.entitir.ontology.db.*;
import org.twelve.entitir.ontology.event.InMemoryWorldEventBus;
import org.twelve.entitir.ontology.runtime.LazySetValue;
import org.twelve.entitir.ontology.runtime.SQLCapture;
import org.twelve.entitir.ontology.world.OntologyWorld;
import org.twelve.gcp.interpreter.value.*;
import java.nio.file.*;
import java.util.*;

/** Experiment adapter only. Executes the real, separately rebuilt Entitir runtime. */
public class BrickSmoke {
    static final ObjectMapper JSON = new ObjectMapper();
    static class ObservedRepository extends SQLiteRepository {
        final List<Map<String,Object>> reads = new ArrayList<>();
        ObservedRepository() { super("jdbc:sqlite::memory:", 20); }
        void record(String method, String table, QuerySpec spec, int rows) {
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("method", method); m.put("table", table); m.put("rows_returned", rows);
            m.put("where", spec.whereClause()); m.put("order", spec.orderClause());
            m.put("limit", spec.limit()); m.put("offset", spec.offset());
            reads.add(m);
        }
        @Override public List<Map<String,Object>> findAll(String t, QuerySpec q) {
            var r = super.findAll(t,q); record("findAll",t,q,r.size()); return r;
        }
        @Override public Map<String,Object> findById(String t, long id) {
            var r=super.findById(t,id); record("findById",t,QuerySpec.EMPTY,r==null?0:1); return r;
        }
        @Override public long count(String t, QuerySpec q) {
            long r=super.count(t,q); record("count",t,q,1); return r;
        }
        @Override public List<Object> selectProjectedScalars(String t, QuerySpec q,
                List<ProjectionColumn> cols, boolean distinct, Integer limit, Integer offset) {
            var r=super.selectProjectedScalars(t,q,cols,distinct,limit,offset);
            record("selectProjectedScalars",t,q,r.size()); return r;
        }
    }
    static Object norm(Value v) {
        if(v instanceof IntValue x) return x.value();
        if(v instanceof FloatValue x) return x.value();
        if(v instanceof StringValue x) return x.value();
        if(v instanceof BoolValue x) return x.value();
        if(v instanceof ArrayValue x) return x.elements().stream().map(BrickSmoke::norm).toList();
        if(v == null || v == UnitValue.INSTANCE) return null;
        throw new IllegalArgumentException("Unsupported result normalization: " + v.getClass().getName());
    }
    public static void main(String[] args) throws Exception {
        JsonNode fixture=JSON.readTree(Path.of(args[0]).toFile());
        String modelId=args[1], queryId=args[2], mode=args[3];
        JsonNode model=null, query=null;
        for(var m:fixture.path("models")) if(m.path("id").asText().equals(modelId)) model=m;
        if(model==null) throw new IllegalArgumentException("Unknown model");
        for(var q:model.path("queries")) if(q.path("id").asText().equals(queryId)) query=q;
        if(query==null || !Set.of("normal","stream").contains(mode)) throw new IllegalArgumentException("Unknown query/mode");
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("sample_id",query.path("sample_id").asText()); result.put("mode",mode);
        try(var repo=new ObservedRepository()) {
            Entitir.reset();
            List<String> definitions=new ArrayList<>();
            for(var d:fixture.path("definitions")) definitions.add(d.toString());
            var world=OntologyWorld.builder().definitions(definitions).repository(repo)
                    .worldEventBus(new InMemoryWorldEventBus()).build();
            world.schemas().values().forEach(repo::createTable);
            for(var e:model.path("equipments")) repo.insert("equipment",Map.of("id",e.path("id").asLong(),
                    "iri",e.path("iri").asText(),"kind",e.path("kind").asText()));
            for(var p:model.path("points")) repo.insert("point",Map.of("id",p.path("id").asLong(),
                    "iri",p.path("iri").asText(),"kind",p.path("kind").asText(),"_equipment",p.path("equipment_id").asLong()));
            repo.reads.clear(); SQLCapture.start();
            long start=System.nanoTime();
            try {
                String expression=query.path("expression").asText();
                Value value;
                if(mode.equals("stream")) value=LazySetValue.runInMemory(()-> {
                    if(!LazySetValue.isForceInMemory()) throw new IllegalStateException("Force flag absent");
                    try { return world.eval(expression); } catch(Exception e) { throw new RuntimeException(e); }
                });
                else value=world.eval(expression);
                result.put("result",norm(value)); result.put("state","ok");
            } catch(Exception e) {
                result.put("state","error"); result.put("exception",e.getClass().getName());
                result.put("message",String.valueOf(e.getMessage()));
            } finally {
                result.put("eval_ns",System.nanoTime()-start);
                result.put("lowering_capture",SQLCapture.collect());
                result.put("completed_repository_reads",repo.reads);
                result.put("force_flag_restored",!LazySetValue.isForceInMemory());
                result.put("sqlite_version",org.sqlite.JDBC.class.getPackage().getImplementationVersion());
            }
        } catch(Exception e) {
            result.put("state","setup_error"); result.put("exception",e.getClass().getName());
            result.put("message",String.valueOf(e.getMessage()));
        }
        Files.writeString(Path.of(args[4]),JSON.writerWithDefaultPrettyPrinter().writeValueAsString(result)+"\n");
    }
}
