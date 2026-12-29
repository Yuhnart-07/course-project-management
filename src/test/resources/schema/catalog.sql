-- Compare independently of object OIDs and constraint names.
WITH tables AS (
    SELECT c.oid, c.relname AS t
    FROM pg_class c JOIN pg_namespace n ON c.relnamespace = n.oid
    WHERE n.nspname = 'public' AND c.relkind IN ('r','p') AND c.relname <> 'flyway_schema_history'
)
SELECT t || ' column ' || a.attnum || ' ' || a.attname || ' ' ||
       format_type(a.atttypid, a.atttypmod) || ' ' || a.attnotnull || ' ' ||
       a.attidentity::text || ' ' || coalesce(pg_get_expr(d.adbin,d.adrelid),'') AS definition
FROM tables JOIN pg_attribute a ON a.attrelid = tables.oid
LEFT JOIN pg_attrdef d ON d.adrelid = a.attrelid AND d.adnum = a.attnum
WHERE a.attnum > 0 AND NOT a.attisdropped
UNION ALL
SELECT t || ' ' || replace(pg_get_constraintdef(k.oid), 'REFERENCES expected.', 'REFERENCES ')
FROM tables JOIN pg_constraint k ON k.conrelid = tables.oid
WHERE k.contype <> 'n'
UNION ALL
SELECT t || ' index ' || i.indisunique || ' ' || i.indnullsnotdistinct || ' ' ||
       i.indisvalid || ' ' || substring(pg_get_indexdef(i.indexrelid) FROM 'USING .*')
FROM tables JOIN pg_index i ON i.indrelid = tables.oid
WHERE NOT EXISTS (SELECT FROM pg_constraint k WHERE k.conindid = i.indexrelid AND k.contype IN ('p','u'))
ORDER BY 1
