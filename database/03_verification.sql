-- Consultas no destructivas; no prueban rechazos de operaciones.
USE forge_pc_solutions;
SELECT VERSION() AS version_mysql, @@session.sql_mode AS modo_sql,
       @@session.foreign_key_checks AS fk_activas;
SELECT TABLE_NAME,CONSTRAINT_NAME,ENFORCED FROM information_schema.TABLE_CONSTRAINTS
WHERE TABLE_SCHEMA=DATABASE() AND CONSTRAINT_TYPE='CHECK' ORDER BY TABLE_NAME,CONSTRAINT_NAME;
SELECT TABLE_NAME, ENGINE, TABLE_COLLATION FROM information_schema.TABLES
WHERE TABLE_SCHEMA=DATABASE() ORDER BY TABLE_NAME;
SELECT COUNT(*) AS columnas_explicitas FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE();
SELECT CONSTRAINT_TYPE, COUNT(*) AS cantidad FROM information_schema.TABLE_CONSTRAINTS
WHERE TABLE_SCHEMA=DATABASE() GROUP BY CONSTRAINT_TYPE;
SELECT TABLE_NAME, INDEX_NAME, NON_UNIQUE, COLUMN_NAME, EXPRESSION FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA=DATABASE() ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX;
SELECT c.id,c.nombre,c.apellido,COUNT(e.codigo) AS encargos FROM clientes c
LEFT JOIN encargos e ON c.id=e.cliente_id GROUP BY c.id,c.nombre,c.apellido ORDER BY c.id;
SELECT codigo,cliente_id,tipo,estado,resolucion,gama_grafica,carga_trabajo,memoria_ecc,cantidad_monitores,wifi
FROM encargos ORDER BY RIGHT(codigo,5);
SELECT ultimo_valor, (SELECT COALESCE(MAX(CAST(RIGHT(codigo,5) AS UNSIGNED)),0) FROM encargos) AS maximo_existente
FROM secuencias WHERE nombre='ENCARGOS';
