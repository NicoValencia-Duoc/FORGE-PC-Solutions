# FORGE 07.08 R00 — Diccionario de datos

Candidatura a ratificación. Base `forge_pc_solutions`; InnoDB; utf8mb4 / utf8mb4_0900_ai_ci. Identificadores textuales (codigo, rut, nombre de secuencia) y enumeraciones: ASCII / ascii_bin; comprobaciones categóricas exactas. Teléfono restringido a dígitos ASCII. Modo estricto, claves foráneas y CHECK activos.

## clientes

| Columna | Tipo SQL | Admite NULL | Contrato |
|---|---|---|---|
| id | INT | NO | PK; AUTO_INCREMENT |
| nombre | VARCHAR(50) | NO | CK-C01; texto no vacío |
| apellido | VARCHAR(50) | NO | CK-C02; texto no vacío |
| correo | VARCHAR(100) | NO | CK-C03; texto no vacío; formato en Java |
| telefono | CHAR(9) | NO | CK-C04; nueve dígitos |
| rut | VARCHAR(10) | NO | UQ01; CK-C05; formato canónico; módulo 11 en Java |
| direccion | VARCHAR(200) | NO | CK-C06; texto no vacío |
| fecha_registro | DATE | NO | Valor proporcionado por Java |

## encargos

| Columna | Tipo SQL | Admite NULL | Contrato |
|---|---|---|---|
| codigo | CHAR(11) | NO | PK; CK-E01; UGC03 sobre sufijo |
| cliente_id | INT | NO | FK01 → clientes.id |
| tipo | VARCHAR(11) | NO | CK-E02; CK-E14 |
| procesador | VARCHAR(100) | NO | CK-E03 |
| ram | SMALLINT | NO | CK-E04 |
| almacenamiento | SMALLINT | NO | CK-E05 |
| costo_base | BIGINT | NO | CK-E06 |
| estado | VARCHAR(13) | NO | CK-E07; DEFAULT SOLICITADO |
| resolucion | VARCHAR(7) | SÍ | CK-E08; CK-E14; DEFAULT NULL |
| gama_grafica | VARCHAR(7) | SÍ | CK-E09; CK-E14; DEFAULT NULL |
| carga_trabajo | VARCHAR(19) | SÍ | CK-E10; CK-E14; DEFAULT NULL |
| memoria_ecc | BOOLEAN | SÍ | CK-E11; CK-E14; DEFAULT NULL |
| cantidad_monitores | TINYINT | SÍ | CK-E12; CK-E14; DEFAULT NULL |
| wifi | BOOLEAN | SÍ | CK-E13; CK-E14; DEFAULT NULL |

## secuencias

| Columna | Tipo SQL | Admite NULL | Contrato |
|---|---|---|---|
| nombre | VARCHAR(20) | NO | PK; CK-S01 |
| ultimo_valor | INT | NO | CK-S02; DEFAULT 0 |

## Claves e índices

- PRIMARY KEY clientes(id), encargos(codigo), secuencias(nombre).
- uq_clientes_rut UNIQUE(rut).
- uq_encargos_correlativo UNIQUE funcional ((RIGHT(codigo, 5))).
- fk_encargos_cliente FOREIGN KEY(cliente_id) REFERENCES clientes(id) ON DELETE RESTRICT ON UPDATE RESTRICT. Índice de soporte en cliente_id.
- Sin índices opcionales ni triggers.

## Restricciones CHECK

| ID | Nombre | Regla |
|---|---|---|
| CK-C01 | chk_clientes_nombre | nombre contiene algún carácter no blanco |
| CK-C02 | chk_clientes_apellido | apellido contiene algún carácter no blanco |
| CK-C03 | chk_clientes_correo | correo contiene algún carácter no blanco |
| CK-C04 | chk_clientes_telefono | 9 dígitos ASCII |
| CK-C05 | chk_clientes_rut | cuerpo de 1–8 dígitos, primero distinto de 0; guion; DV 0–9 o K; sin caracteres adicionales |
| CK-C06 | chk_clientes_direccion | direccion contiene algún carácter no blanco |
| CK-E01 | chk_encargos_codigo | 11 caracteres; ^FRG-[GWO]-[0-9]{5}$; sufijo distinto de 00000 |
| CK-E02 | chk_encargos_tipo | GAMING, WORKSTATION, OFFICE; comparación exacta |
| CK-E03 | chk_encargos_procesador | procesador contiene algún carácter no blanco |
| CK-E04 | chk_encargos_ram | 8, 16, 32, 64, 128 |
| CK-E05 | chk_encargos_almacenamiento | 256, 512, 1024, 2048, 4096 |
| CK-E06 | chk_encargos_costo_base | 100000–10000000 inclusive |
| CK-E07 | chk_encargos_estado | SOLICITADO, EN_ENSAMBLAJE, LISTO, ENTREGADO; comparación exacta |
| CK-E08 | chk_encargos_resolucion | NULL o FULL_HD, QHD, UHD; comparación exacta |
| CK-E09 | chk_encargos_gama_grafica | NULL o ENTRADA, MEDIA, ALTA; comparación exacta |
| CK-E10 | chk_encargos_carga_trabajo | NULL o EDICION_AUDIOVISUAL, RENDERIZADO_3D, CALCULO_CIENTIFICO; comparación exacta |
| CK-E11 | chk_encargos_memoria_ecc | NULL o 0/1 |
| CK-E12 | chk_encargos_cantidad_monitores | NULL o 1–3 |
| CK-E13 | chk_encargos_wifi | NULL o 0/1 |
| CK-E14 | chk_encargos_subtipo | exactamente los 2 atributos específicos correspondientes no nulos; los otros 4 nulos |
| CK-S01 | chk_secuencias_nombre | exactamente ENCARGOS |
| CK-S02 | chk_secuencias_valor | 0–99999 inclusive |

## Límites de alcance

El índice funcional no evita reutilización tras eliminación por sí solo: el contador y el protocolo transaccional son obligatorios. La inicialización debe preservar el contador existente. El ID de cliente positivo y la inmutabilidad de identidades se protegen mediante generación y DAO; no se añade CHECK al AUTO_INCREMENT. SQL no valida módulo 11 ni formato completo de correo. P01: sin comprobación permanente prefijo/tipo. P07 y variantes R/I pendientes. AJ01–AJ04: limitar RUT en Java y repetir pruebas, conservando 06.09 R00. Los valores predeterminados no sustituyen los contratos de creación del DAO.
