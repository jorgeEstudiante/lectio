# Lector oración por oración

Aplicación web minimalista que permite leer libros **oración por oración**. Carga archivos EPUB y PDF, procesa el texto en tiempo real sin almacenamiento permanente, y presenta una interfaz limpia con la oración centralizada.

## Características

- **Carga de libros**: soporta EPUB y PDF mediante arrastrar y soltar o selector de archivos
- **Lectura oración por oración**: navegación con botones o teclado (flechas izquierda/derecha, espacio)
- **Navegación por capítulos**: salta entre capítulos del libro
- **Oración aleatoria**: salta a una oración al azar
- **Búsqueda**: busca texto dentro del libro y navega entre resultados
- **Procesamiento en memoria**: el libro solo vive en la sesión del usuario, sin persistencia en disco
- **Interfaz minimalista**: diseño limpio con tipografía serif, oración centrada y barra de progreso

## Tecnologías

- **Java 21** + **Spring Boot 3.3.5**
- **Thymeleaf** (templates HTML)
- **Apache PDFBox 3.0.3** (extracción de texto PDF)
- **BreakIterator** con locale español (división en oraciones)
- **Maven** (gestión de dependencias)

## Requisitos

- JDK 21 o superior
- Maven 3.8+ (o usar el wrapper incluido `mvnw.cmd`)

## Construcción y ejecución

```bash
# Clonar
git clone https://github.com/jorgeEstudiante/lectio.git
cd lectio

# Compilar y empaquetar
mvnw package -DskipTests

# Ejecutar
java -jar target/lector-oracion-1.0.0.jar
```

La aplicación arranca en `http://localhost:8080`.

## Uso

1. Abrir `http://localhost:8080`
2. Arrastrar o seleccionar un archivo EPUB o PDF
3. Leer oración por oración usando los botones **Anterior** / **Siguiente**
4. Usar el selector de **capítulos** o el botón **Aleatorio** para saltar
5. Escribir en el campo **Buscar** para encontrar oraciones específicas
6. Atajos de teclado: `←` anterior, `→` o `Espacio` siguiente

## Estructura del proyecto

```
src/main/java/duoc/cl/lector/
├── LectorOracionApplication.java    # Entry point
├── controller/
│   ├── LibroController.java         # Carga y portada
│   └── LecturaController.java       # Navegación y búsqueda
├── model/
│   ├── Libro.java                   # Modelo del libro
│   └── Capitulo.java                # Modelo del capítulo
└── service/
    ├── ProcesadorLibroService.java   # Parseo EPUB/PDF
    └── SesionLecturaService.java     # Estado de lectura
```

## Licencia

Proyecto académico — Duoc UC, Desarrollo Full Stack I.
