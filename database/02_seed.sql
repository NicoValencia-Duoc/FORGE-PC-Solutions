-- Datos sintéticos. Solo se insertan sobre un esquema vacío e inicializado.
-- No utilizar --force. Ejecutar sin otras sesiones de aplicación activas.
USE forge_pc_solutions;
SET SESSION sql_mode = 'STRICT_ALL_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION';
SET SESSION foreign_key_checks = 1;
START TRANSACTION;
SET @anterior = NULL;
SELECT ultimo_valor INTO @anterior FROM secuencias WHERE nombre = 'ENCARGOS' FOR UPDATE;
SET @cargar = COALESCE(@anterior = 0 AND NOT EXISTS (SELECT 1 FROM clientes)
    AND NOT EXISTS (SELECT 1 FROM encargos), 0);

-- Los RUT son ejemplos matemáticamente válidos, no identidades verificadas.
INSERT INTO clientes (nombre,apellido,correo,telefono,rut,direccion,fecha_registro)
SELECT 'Cliente','Alfa','alfa@example.invalid','000000001','1000005-K','Dirección ficticia 001','2026-12-13' WHERE @cargar;
SET @alfa = LAST_INSERT_ID();
INSERT INTO clientes (nombre,apellido,correo,telefono,rut,direccion,fecha_registro)
SELECT 'Cliente','Beta','beta@example.invalid','000000002','1000013-0','Dirección ficticia 002','2026-12-13' WHERE @cargar;
SET @beta = LAST_INSERT_ID();
INSERT INTO clientes (nombre,apellido,correo,telefono,rut,direccion,fecha_registro)
SELECT 'Cliente','Gamma','gamma@example.invalid','000000003','1000006-8','Dirección ficticia 003','2026-12-13' WHERE @cargar;
SET @gamma = LAST_INSERT_ID();
INSERT INTO clientes (nombre,apellido,correo,telefono,rut,direccion,fecha_registro)
SELECT 'Cliente','Delta','delta@example.invalid','000000004','1000007-6','Dirección ficticia 004','2026-12-13' WHERE @cargar;

-- La carga inicial reserva los seis correlativos en una sola transacción.
UPDATE secuencias SET ultimo_valor = 6 WHERE nombre = 'ENCARGOS' AND @cargar;
INSERT INTO encargos (codigo,cliente_id,tipo,procesador,ram,almacenamiento,costo_base,resolucion,gama_grafica)
SELECT 'FRG-G-00001',@alfa,'GAMING','CPU Gaming A',32,1024,800000,'QHD','MEDIA' WHERE @cargar;
INSERT INTO encargos (codigo,cliente_id,tipo,procesador,ram,almacenamiento,costo_base,carga_trabajo,memoria_ecc)
SELECT 'FRG-W-00002',@alfa,'WORKSTATION','CPU WS A',64,2048,800000,'RENDERIZADO_3D',1 WHERE @cargar;
INSERT INTO encargos (codigo,cliente_id,tipo,procesador,ram,almacenamiento,costo_base,cantidad_monitores,wifi)
SELECT 'FRG-O-00003',@alfa,'OFFICE','CPU Office A',16,512,800000,2,1 WHERE @cargar;
INSERT INTO encargos (codigo,cliente_id,tipo,procesador,ram,almacenamiento,costo_base,resolucion,gama_grafica)
SELECT 'FRG-G-00004',@beta,'GAMING','CPU Gaming B',16,512,650000,'FULL_HD','ENTRADA' WHERE @cargar;
INSERT INTO encargos (codigo,cliente_id,tipo,procesador,ram,almacenamiento,costo_base,cantidad_monitores,wifi)
SELECT 'FRG-O-00005',@beta,'OFFICE','CPU Office B',8,256,300000,1,0 WHERE @cargar;
INSERT INTO encargos (codigo,cliente_id,tipo,procesador,ram,almacenamiento,costo_base,carga_trabajo,memoria_ecc)
SELECT 'FRG-W-00006',@gamma,'WORKSTATION','CPU WS B',128,4096,1500000,'CALCULO_CIENTIFICO',0 WHERE @cargar;
COMMIT;
SELECT IF(@cargar,'CARGA_INICIAL_OK','OMITIDA: esquema no vacío o secuencia no inicializada') AS resultado;
