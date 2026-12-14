# FORGE 07.08 R00 — Normalización

Dictamen ratificado en 07.07: conservar ER01, bajo las dependencias funcionales declaradas y el tratamiento práctico de NULL en SQL.

| Tabla | Claves | Dependencias principales |
|---|---|---|
| clientes | id, rut | Cada clave determina todos los atributos restantes. |
| encargos | codigo | codigo determina cliente_id, tipo, procesador, ram, almacenamiento, costo_base, estado y los seis atributos específicos. |
| secuencias | nombre (identificador operativo) | nombre determina ultimo_valor. |

El sufijo RIGHT(codigo,5) es una expresión única, no una columna lógica ordinaria. codigo determina el sufijo y este identifica un registro existente. Las dependencias se analizan sobre el diseño operativo, no a partir de coincidencias de los datos.

## 1FN
Valores escalares, sin listas ni grupos repetidos. Los NULL de encargos representan características inaplicables; esta es una evaluación práctica SQL, no una afirmación sobre el modelo relacional clásico sin nulos.

## 2FN
Las claves declaradas son simples. Los segmentos de codigo no forman una clave compuesta. No se identifican dependencias parciales.

## 3FN
Bajo las dependencias declaradas, no se identifican determinantes no clave que determinen globalmente atributos no primos. El tipo determina aplicabilidad, no el valor concreto de cada característica.

P01 pendiente: si el tipo puede cambiar, codigo conserva el tipo de origen y tipo representa el actual; si se prohíbe, existe redundancia semántica controlable. La dependencia codigo → tipo no viola por sí misma 3FN, pues codigo es clave. No se impone aún correspondencia permanente.

secuencias almacena el último correlativo confirmado histórico, que no puede deducirse del máximo de encargos existentes después de eliminaciones. Se conserva como infraestructura operativa de una fila; la conclusión de normalización se refiere al esquema y dependencias declaradas.

No se almacenan precios calculados, resúmenes ni datos personales duplicados. No se requiere descomposición adicional. La verificación física en MySQL sigue pendiente.
