# 💊 RecetaYa EFT

**Evaluación Final Transversal · JVY0101**  
Java: Diseño y Construcción de Soluciones Nativas en Nube · Duoc UC

Solución académica distribuida para gestionar usuarios y recetas médicas, con persistencia relacional y notificaciones serverless. Se conserva el dominio de RecetaYa en dos microservicios.

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.0-6DB33F?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Swarm-2496ED?logo=docker&logoColor=white)
![AWS](https://img.shields.io/badge/AWS-EC2%20%7C%20SQS%20%7C%20Lambda%20%7C%20S3-FF9900)
![GitHub Actions](https://img.shields.io/badge/GitHub-Actions-2088FF?logo=githubactions&logoColor=white)
![Postman](https://img.shields.io/badge/Postman-REST-FF6C37?logo=postman&logoColor=white)

## 🏗️ Arquitectura

![Arquitectura RecetaYa EFT](docs/architecture/arquitectura.png)

[Diagrama editable en Draw.io](docs/architecture/arquitectura.drawio)

| Componente | Puerto | Responsabilidad |
|---|---:|---|
| msvc-usuario | 8081 | CRUD de usuarios, roles MEDICO y FARMACEUTICO |
| msvc-receta | 8082 | CRUD de recetas y detalles, validación del médico por REST, publicación de eventos |
| MySQL usuario | 3306 interno | Persistencia de usuarios |
| MySQL receta | 3306 interno | Persistencia de recetas y detalles |
| AWS Lambda | — | Consume SQS y escribe comprobantes JSON en S3 |

Las recetas mantienen `medicoId` como referencia remota. Cada receta contiene uno o más detalles de medicamento, relacionados mediante `@OneToMany` y `@ManyToOne`. No hay claves foráneas entre microservicios. Inventario y dispensación ya no son servicios independientes: los estados históricos de la receta se conservan como transiciones manuales, sin gestión automática de stock.

## 📁 Estructura

```text
recetaya-eft/
├── msvc-usuario/
├── msvc-receta/
├── recetaya-lambda/
├── .github/workflows/ci-cd.yml
├── docker-compose.yml
├── docker-stack.yml
├── scripts/
├── postman/
├── docs/
└── .env.example
```

Cada API utiliza las capas `controller`, `service`, `repository`, `model` y `dto`.

## 🚀 Ejecución local

Requisitos: Java 21, Docker Desktop (Linux containers), Git y VS Code con Extension Pack for Java. Maven Wrapper está incluido.

En PowerShell, desde la raíz:

```powershell
Copy-Item .env.example .env
# Editar .env y reemplazar las contraseñas antes de ejecutar.
docker compose up -d --build
docker compose ps
docker compose logs -f msvc-receta
```

- Usuarios: http://localhost:8081/api/usuarios
- Recetas: http://localhost:8082/api/recetas
- Importar `postman/RecetaYa_EFT.postman_collection.json` en Postman.
- Para detener sin eliminar datos: `docker compose down`.

Sin Docker, ejecutar cada wrapper en terminales independientes (H2 en memoria):

```powershell
cd msvc-usuario
.\mvnw.cmd spring-boot:run
# En otra terminal, desde la raíz:
cd msvc-receta
.\mvnw.cmd spring-boot:run
```

## 🧪 Compilación y pruebas

Desde cada módulo: `.\mvnw.cmd clean verify` (Windows) o `./mvnw clean verify` (Linux/macOS). Repetir en `msvc-usuario`, `msvc-receta` y `recetaya-lambda`. Los JAR se generan en `target/`.

| Método | Ruta | Resultado esperado |
|---|---|---|
| GET / POST | /api/usuarios | 200 / 201 |
| GET / PUT / DELETE | /api/usuarios/{id} | 200 o 404 |
| GET / POST | /api/recetas | 200 / 201 |
| GET / PUT / DELETE | /api/recetas/{id} | 200 o 404 |
| PATCH | /api/recetas/{id}/estado?estado=RESERVADA | 200 o 409 |
| POST | /api/recetas/{id}/notificar | 202 con messageId (AWS configurado) |

Ejemplo de receta: primero crear un usuario MEDICO y utilizar su ID real.

```json
{
  "medicoId": 1,
  "sucursal": "Santiago",
  "detalles": [
    { "medicamentoId": 101, "cantidad": 2 },
    { "medicamentoId": 102, "cantidad": 1 }
  ]
}
```

## ☁️ Despliegue AWS Academy

- Dos instancias EC2: manager y worker.
- Docker Swarm, redes overlay, volúmenes MySQL y réplicas.
- GitHub Actions compila, prueba y publica imágenes en GHCR.
- Con `DEPLOY_AWS=true`, el pipeline configura S3/SQS/Lambda y despliega el stack en EC2.
- Consumidor: Lambda Java 21; productor: endpoint de notificación de receta.
- Acceso de demostración por túnel SSH (sin publicar APIs ni bases de datos a Internet).

[Guía de laboratorio AWS y GitHub](docs/LAB_AWS.md) · [Checklist de rúbrica](docs/RUBRICA.md)

## 🌿 Control de versiones

`main` → versión estable; `develop` → integración; `feature/*` → cambios individuales mediante Pull Request. No incluir credenciales, archivos PEM ni datos reales de pacientes.

> Estado: plantilla adaptada para el EFT. La ejecución y evidencia en AWS Academy deben verificarse en el laboratorio. Uso de IA: apoyo en adaptación del código, documentación y diagramas; revisar, validar y declarar este apoyo según las instrucciones docentes. Las justificaciones y reflexiones personales deben ser elaboradas por el estudiante.
