-- FORGE 07.09 R00 | Instalación inicial MySQL 8.4.
-- Ejecutar sin --force. No elimina ni reemplaza tablas existentes.
SET SESSION sql_mode = 'STRICT_ALL_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION';
SET SESSION foreign_key_checks = 1;
CREATE DATABASE IF NOT EXISTS forge_pc_solutions
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE forge_pc_solutions;

-- Datos independientes del cliente.
CREATE TABLE clientes (
    id INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(50) NOT NULL,
    apellido VARCHAR(50) NOT NULL,
    correo VARCHAR(100) NOT NULL,
    telefono CHAR(9) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    rut VARCHAR(10) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    direccion VARCHAR(200) NOT NULL,
    fecha_registro DATE NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_clientes_rut UNIQUE (rut),
    CONSTRAINT chk_clientes_nombre CHECK (REGEXP_LIKE(nombre, '[^[:space:]]')),
    CONSTRAINT chk_clientes_apellido CHECK (REGEXP_LIKE(apellido, '[^[:space:]]')),
    CONSTRAINT chk_clientes_correo CHECK (REGEXP_LIKE(correo, '[^[:space:]]')),
    CONSTRAINT chk_clientes_telefono CHECK (CHAR_LENGTH(telefono) = 9 AND NOT REGEXP_LIKE(telefono, '[^0-9]')),
    CONSTRAINT chk_clientes_rut CHECK (REGEXP_LIKE(rut, '^[1-9][0-9]{0,7}-[0-9K]$', 'c') AND NOT REGEXP_LIKE(rut, '[^0-9K-]')),
    CONSTRAINT chk_clientes_direccion CHECK (REGEXP_LIKE(direccion, '[^[:space:]]'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ER01: datos comunes y características de los tres subtipos.
CREATE TABLE encargos (
    codigo CHAR(11) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    cliente_id INT NOT NULL,
    tipo VARCHAR(11) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    procesador VARCHAR(100) NOT NULL,
    ram SMALLINT NOT NULL,
    almacenamiento SMALLINT NOT NULL,
    costo_base BIGINT NOT NULL,
    estado VARCHAR(13) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'SOLICITADO',
    resolucion VARCHAR(7) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
    gama_grafica VARCHAR(7) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
    carga_trabajo VARCHAR(19) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
    memoria_ecc BOOLEAN DEFAULT NULL,
    cantidad_monitores TINYINT DEFAULT NULL,
    wifi BOOLEAN DEFAULT NULL,
    PRIMARY KEY (codigo),
    INDEX idx_encargos_cliente (cliente_id),
    CONSTRAINT fk_encargos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_encargos_codigo CHECK (
        CHAR_LENGTH(codigo) = 11 AND REGEXP_LIKE(codigo, '^FRG-[GWO]-[0-9]{5}$', 'c')
        AND RIGHT(codigo, 5) <> '00000'),
    CONSTRAINT chk_encargos_tipo CHECK (CAST(tipo AS BINARY) IN ('GAMING','WORKSTATION','OFFICE')),
    CONSTRAINT chk_encargos_procesador CHECK (REGEXP_LIKE(procesador, '[^[:space:]]')),
    CONSTRAINT chk_encargos_ram CHECK (ram IN (8,16,32,64,128)),
    CONSTRAINT chk_encargos_almacenamiento CHECK (almacenamiento IN (256,512,1024,2048,4096)),
    CONSTRAINT chk_encargos_costo_base CHECK (costo_base BETWEEN 100000 AND 10000000),
    CONSTRAINT chk_encargos_estado CHECK (CAST(estado AS BINARY) IN ('SOLICITADO','EN_ENSAMBLAJE','LISTO','ENTREGADO')),
    CONSTRAINT chk_encargos_resolucion CHECK (CAST(resolucion AS BINARY) IN ('FULL_HD','QHD','UHD')),
    CONSTRAINT chk_encargos_gama_grafica CHECK (CAST(gama_grafica AS BINARY) IN ('ENTRADA','MEDIA','ALTA')),
    CONSTRAINT chk_encargos_carga_trabajo CHECK (CAST(carga_trabajo AS BINARY) IN ('EDICION_AUDIOVISUAL','RENDERIZADO_3D','CALCULO_CIENTIFICO')),
    CONSTRAINT chk_encargos_memoria_ecc CHECK (memoria_ecc IN (0,1)),
    CONSTRAINT chk_encargos_cantidad_monitores CHECK (cantidad_monitores BETWEEN 1 AND 3),
    CONSTRAINT chk_encargos_wifi CHECK (wifi IN (0,1)),
    -- Solo dos atributos específicos presentes por registro.
    CONSTRAINT chk_encargos_subtipo CHECK (
        (tipo = 'GAMING' AND resolucion IS NOT NULL AND gama_grafica IS NOT NULL
         AND carga_trabajo IS NULL AND memoria_ecc IS NULL AND cantidad_monitores IS NULL AND wifi IS NULL)
        OR (tipo = 'WORKSTATION' AND resolucion IS NULL AND gama_grafica IS NULL
         AND carga_trabajo IS NOT NULL AND memoria_ecc IS NOT NULL AND cantidad_monitores IS NULL AND wifi IS NULL)
        OR (tipo = 'OFFICE' AND resolucion IS NULL AND gama_grafica IS NULL
         AND carga_trabajo IS NULL AND memoria_ecc IS NULL AND cantidad_monitores IS NOT NULL AND wifi IS NOT NULL)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Unicidad del sufijo, incluso entre prefijos distintos.
CREATE UNIQUE INDEX uq_encargos_correlativo ON encargos ((RIGHT(codigo, 5)));

-- Contador histórico, independiente de la eliminación de encargos.
CREATE TABLE secuencias (
    nombre VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    ultimo_valor INT NOT NULL DEFAULT 0,
    PRIMARY KEY (nombre),
    CONSTRAINT chk_secuencias_nombre CHECK (CAST(nombre AS BINARY) = 'ENCARGOS'),
    CONSTRAINT chk_secuencias_valor CHECK (ultimo_valor BETWEEN 0 AND 99999)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
INSERT INTO secuencias (nombre, ultimo_valor) VALUES ('ENCARGOS', 0);
