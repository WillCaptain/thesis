-- A05 baseline: PostgreSQL RLS expressing the shared A01 policy intents.
-- Same roles/data intent as shared-policy-intent.json. Not an Entitir oracle.
-- Requires: CREATE ROLE / FORCE ROW LEVEL SECURITY on equipment & point.

BEGIN;

CREATE TABLE IF NOT EXISTS equipment (
  id BIGINT PRIMARY KEY,
  iri TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS point (
  id BIGINT PRIMARY KEY,
  iri TEXT NOT NULL,
  kind TEXT,
  equipment_id BIGINT REFERENCES equipment(id)
);

ALTER TABLE equipment ENABLE ROW LEVEL SECURITY;
ALTER TABLE equipment FORCE ROW LEVEL SECURITY;
ALTER TABLE point ENABLE ROW LEVEL SECURITY;
ALTER TABLE point FORCE ROW LEVEL SECURITY;

-- role: full — SELECT both tables
DROP POLICY IF EXISTS full_equipment ON equipment;
CREATE POLICY full_equipment ON equipment FOR SELECT TO app_full USING (true);
DROP POLICY IF EXISTS full_point ON point;
CREATE POLICY full_point ON point FOR SELECT TO app_full USING (true);

-- role: equipment_only — Equipment SELECT; no Point rows
DROP POLICY IF EXISTS eq_only_equipment ON equipment;
CREATE POLICY eq_only_equipment ON equipment FOR SELECT TO app_equipment_only USING (true);
DROP POLICY IF EXISTS eq_only_point ON point;
CREATE POLICY eq_only_point ON point FOR SELECT TO app_equipment_only USING (false);

-- role: field_denied — can see Point rows but view hides kind (column privilege / view asymmetry)
-- Documented asymmetry: RLS is row-level; column deny needs separate GRANT/VIEW.
CREATE OR REPLACE VIEW point_no_kind AS
  SELECT id, iri, equipment_id FROM point;
REVOKE ALL ON point FROM app_field_denied;
GRANT SELECT ON point_no_kind TO app_field_denied;
GRANT SELECT ON equipment TO app_field_denied;

-- role: edge_denied — Point readable but join to equipment blocked via security barrier view
CREATE OR REPLACE VIEW point_no_edge WITH (security_barrier) AS
  SELECT id, iri, kind FROM point;
GRANT SELECT ON point_no_edge TO app_edge_denied;
REVOKE SELECT ON equipment FROM app_edge_denied;

-- role: none — no grants

COMMIT;

-- Asymmetry (must stay public for fair comparison):
-- 1. Field deny uses VIEW/column GRANT, not pure RLS predicate.
-- 2. Sink/operator (to_list vs count) cannot be expressed in RLS; needs SQL AST baseline.
-- 3. Outline expressions must be lowered to SQL before this baseline applies.
