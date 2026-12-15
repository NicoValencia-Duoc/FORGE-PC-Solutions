# FORGE — PC Solutions

**Evaluación Final Transversal – Encargo con Defensa DSY1102**  
**Integrantes:** Giordano Salinas y Nicolás Valencia  
**Sección:** 002D

## 1\. Definición del negocio

Empresa especializada en el ensamblaje de computadores personalizados según las necesidades y presupuesto de cada cliente. Actualmente, gestiona sus encargos mediante registros manuales, lo que genera errores en las cotizaciones y dificultades para realizar su seguimiento. Necesita una aplicación que centralice los encargos, calcule sus precios y permita administrar sus estados.

## 2\. Elemento principal, atributos comunes y tipos

El elemento principal corresponde al encargo de ensamblaje de un computador personalizado, el cual puede clasificarse en tres tipos: Gaming, Workstation y Office.

### Atributos comunes

|Atributo|Restricción|
|-|-|
|Código del encargo (ID)|Identificador único e inmutable|
|Cliente|Asociado obligatoriamente al encargo|
|Procesador|Texto obligatorio|
|Memoria RAM|8, 16, 32, 64 o 128 GB|
|Almacenamiento|256, 512, 1024, 2048 o 4096 GB|
|Costo base de componentes|Entre $100.000 y $10.000.000 CLP|
|Estado del encargo|Lista cerrada de estados|

### Tipos de encargos y atributos específicos

|Tipo|Atributo específico|Rango u opciones|
|-|-|-|
|Gaming|Resolución objetivo|1080p, 1440p o 2160p|
|Gaming|Gama gráfica|Entrada, media o alta|
|Workstation|Carga de trabajo|Edición audiovisual, renderizado 3D o cálculo científico|
|Workstation|Memoria ECC|Sí o no|
|Office|Cantidad de monitores|Entre 1 y 3|
|Office|Conectividad Wi-Fi|Sí o no|

## 3\. Valor calculado y reglas de cálculo

El valor calculado corresponde al precio final del encargo, expresado en pesos chilenos. Se obtiene mediante la suma del costo base de los componentes, la tarifa de ensamblaje y los cargos adicionales correspondientes a las características específicas de cada tipo.

### Gaming

* Tarifa base de ensamblaje: $40.000.
* Resolución objetivo: 1080p sin recargo, 1440p con recargo de $10.000 y 2160p con recargo de $20.000.
* Gama gráfica: entrada sin recargo, media con recargo de $10.000 y alta con recargo de $20.000.

### Workstation

* Tarifa base de ensamblaje: $50.000.
* Carga de trabajo: edición audiovisual con recargo de $10.000, renderizado 3D con recargo de $20.000 y cálculo científico con recargo de $30.000.
* Memoria ECC: recargo de $15.000 si se solicita su configuración y pruebas.

### Office

* Tarifa base de ensamblaje: $30.000.
* Cantidad de monitores: recargo de $5.000 por cada monitor adicional al primero.
* Conectividad Wi-Fi: recargo de $5.000 si se solicita su configuración.

Los recargos corresponden a servicios de configuración y pruebas, puesto que el valor del hardware ya se encuentra incluido en el costo base de los componentes.

## 4\. Comportamiento común

Los tres tipos de encargos comparten el comportamiento de generar un resumen de la configuración solicitada por el cliente, incluyendo los atributos comunes y las características específicas de cada tipo de computador.

Este comportamiento se representa mediante la interfaz `Resumible`.

## 5\. Entidad relacionada y sus atributos

La entidad relacionada corresponde al Cliente. Cada cliente puede tener varios encargos asociados, mientras que cada encargo pertenece obligatoriamente a un único cliente, estableciendo una relación de uno a muchos.

|Atributo|Restricción|
|-|-|
|ID del cliente|Identificador único, positivo e inmutable|
|Nombre|Obligatorio, máximo 50 caracteres|
|Apellido|Obligatorio, máximo 50 caracteres|
|Correo electrónico|Obligatorio, formato válido y máximo 100 caracteres|
|Teléfono|Obligatorio, compuesto por 9 dígitos|
|RUT|Obligatorio, único y con dígito verificador válido|
|Dirección|Obligatoria, máximo 200 caracteres|
|Fecha de registro|Asignada automáticamente al registrar al cliente|

## 6\. Identificador único del encargo

Cada encargo contará con un código único, inmutable y generado automáticamente por el sistema. El formato estará compuesto por el prefijo FRG, una letra correspondiente al tipo de encargo y cinco dígitos numéricos, separados mediante guiones.

* Gaming: `FRG-G-00001`.
* Workstation: `FRG-W-00002`.
* Office: `FRG-O-00003`.

## 7\. Estados y orden

1. **Solicitado:** el encargo ha sido registrado en el sistema.
2. **En ensamblaje:** el computador se encuentra en proceso de armado.
3. **Listo:** el computador está terminado y disponible para su entrega.
4. **Entregado:** el computador ha sido entregado al cliente y el encargo ha finalizado.

Todo nuevo encargo se registrará inicialmente en el estado Solicitado.

## 8\. Límites y capacidades para las variantes

Los siguientes límites forman parte de la definición del caso y se aplican según la variante asignada por el docente.

### R2 — Límite por entidad relacionada

Cada cliente podrá tener un máximo de 5 encargos asociados, independientemente de su tipo o estado.

### R3 — Capacidad por tipo

|Tipo de encargo|Capacidad máxima|
|-|-:|
|Gaming|8|
|Workstation|4|
|Office|12|

Para determinar la capacidad utilizada, se contabilizarán únicamente los encargos que no hayan alcanzado el estado Entregado.

## 9\. Validaciones

Los campos obligatorios no podrán quedar vacíos. Se validarán los rangos numéricos, las listas de opciones y el formato y unicidad de los identificadores. Los datos inválidos serán rechazados con mensajes que indiquen qué corregir.

## 10\. Tecnologías y arquitectura

* Java 21 y JavaFX.
* FXML y CSS.
* Maven.
* MySQL y JDBC.
* Git y GitHub.
* IntelliJ IDEA.

La aplicación utiliza el patrón Modelo-Vista-Controlador (MVC) y los patrones DAO y Repository para separar la interfaz, el modelo y la persistencia de datos.

## 11\. Instalación y ejecución

1. Clonar el repositorio y abrir el proyecto en IntelliJ IDEA.
2. Configurar Java 21 como JDK y sincronizar Maven.
3. Ejecutar el script `database/01\_schema.sql` en MySQL.
4. Configurar una cuenta MySQL autorizada para acceder a la base de datos, con los permisos necesarios y una conexión TLS disponible.
5. Configurar las variables de entorno de conexión.
6. Desde la carpeta que contiene `pom.xml`, ejecutar los comandos de Maven indicados a continuación.

|Variable de entorno|Valor|
|-|-|
|`FORGE\_DB\_HOST`|localhost|
|`FORGE\_DB\_PORT`|3306|
|`FORGE\_DB\_NAME`|forge\_pc\_solutions|
|`FORGE\_DB\_USER`|Usuario autorizado de MySQL|
|`FORGE\_DB\_PASSWORD`|Contraseña del usuario|



