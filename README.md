
# FORGE — PC Solutions

## Descripción

FORGE es una aplicación de escritorio destinada a gestionar
encargos de computadores personalizados, permitiendo registrar
clientes y administrar solicitudes de equipos según su finalidad.

El sistema contempla tres tipos de computadores:

- Gaming.
- Workstation.
- Office.

Cada tipo cuenta con características específicas que determinan
su precio final.

## Integrantes

- Nicolás Valencia.
- Giordano Salinas.

## Información académica

- Institución: Duoc UC.
- Asignatura: Programación Orientada a Objetos.
- Sigla: DSY1102.
- Sección: 002D.
- Evaluación Final Transversal.

## Tecnologías utilizadas

- Java 21.
- JavaFX.
- FXML y CSS.
- Maven.
- MySQL.
- JDBC.
- Git y GitHub.
- IntelliJ IDEA.

## Arquitectura

La aplicación utiliza el patrón Modelo-Vista-Controlador (MVC)
y los patrones DAO y Repository para gestionar la persistencia
de datos y separar las responsabilidades del sistema.

## Instalación y ejecución

1. Clonar el repositorio.
2. Abrir el proyecto en IntelliJ IDEA.
3. Configurar Java 21 como JDK del proyecto.
4. Sincronizar las dependencias de Maven.
5. Crear la base de datos utilizando `database/01_schema.sql`.
6. Configurar una cuenta MySQL con los permisos correspondientes.
7. Configurar las variables de entorno de conexión.
8. Ejecutar la aplicación mediante Maven.

## Configuración de la base de datos

| Variable | Valor |
|---|---|
| FORGE_DB_HOST | localhost |
| FORGE_DB_PORT | 3306 |
| FORGE_DB_NAME | forge_pc_solutions |
| FORGE_DB_USER | Usuario autorizado de MySQL |
| FORGE_DB_PASSWORD | Contraseña del usuario |

Las credenciales deben configurarse localmente y no deben
almacenarse en el repositorio.

## Ejecución

Desde la terminal, en la carpeta que contiene el archivo
`pom.xml`, ejecutar:

```powershell
mvn clean compile
mvn javafx:run
```

## Estado del proyecto

En desarrollo.