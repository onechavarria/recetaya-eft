# Laboratorio AWS Academy y GitHub

## 1. Antes de desplegar
1. Iniciar Learner Lab y comprobar que AWS Academy esté activo. Usar una región permitida (por ejemplo, us-east-1).
2. Validar ambos proyectos localmente, ejecutar Maven y probar Postman.
3. Crear repositorio GitHub `recetaya-eft` vacío. No subir .env ni .pem.
4. Desde la raíz del proyecto, crear commits reales y ramas:

```powershell
git init -b main
git add .
git commit -m "Preparar proyecto RecetaYa EFT"
git remote add origin https://github.com/TU_USUARIO/recetaya-eft.git
git push -u origin main
git switch -c develop
git push -u origin develop
git switch -c feature/validacion-eft
# Realizar una mejora o prueba real y agregar los archivos cambiados.
# Crear PR hacia develop; después PR develop hacia main.
```

El despliegue AWS está desactivado por defecto para permitir CI sin credenciales.

## 2. EC2: dos nodos
Crear dos instancias Amazon Linux 2023 x86_64 en la misma VPC y región, con acceso saliente a Internet para imágenes y API de AWS. Usar el perfil de instancia permitido por Academy (habitualmente LabInstanceProfile asociado a LabRole), en ambos nodos. Verificar que permite SQS SendMessage. No copiar credenciales temporales a los contenedores.

Tamaño orientativo: manager t3.medium (4 GiB), worker t3.medium; confirmar disponibilidad y presupuesto de Academy. Volumen EBS gp3 de 20 GiB como punto de partida. Activar IMDSv2 y configurar hop limit 2 para SDK AWS en contenedor. No abrir IMDS a otros equipos. Usar instancias dedicadas a esta prueba.

Configurar dos grupos de seguridad, o uno compartido por los nodos:
- 22 TCP, solo IP pública propia /32 para administración SSH. El pipeline agrega y revoca una regla temporal /32 para el runner.
- 2377 TCP, 7946 TCP/UDP y 4789 UDP solo entre los nodos del mismo SG (regla autorreferenciada). No exponer estos puertos a Internet.
- No abrir 3306, 8081 ni 8082 al mundo. Acceso por SSH.
- Verificar salida HTTPS y conectividad privada entre nodos.

En ambos nodos:

```bash
sudo dnf install -y docker
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user
# Salir y reconectar por SSH antes de continuar.
docker version
```

En manager, usando su dirección IPv4 PRIVADA:

```bash
docker swarm init --advertise-addr IP_PRIVADA_MANAGER
docker swarm join-token worker
docker node update --label-add recetaya_db=true "$(docker node inspect self --format '{{.ID}}')"
```

En worker, ejecutar el comando join que imprime el manager (no publicar el token). Después, en manager:

```bash
docker node ls
```

La etiqueta recetaya_db fija MySQL al manager para conservar sus volúmenes locales. No representa almacenamiento de alta disponibilidad: si ese nodo se pierde, se necesita recuperación del volumen/backup.

## 3. GitHub Actions
En Settings → Secrets and variables → Actions, definir **Repository secrets**:
- AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY, AWS_SESSION_TOKEN: datos temporales de AWS Details de Learner Lab (renovar cuando expiren).
- SSH_KEY: contenido de la clave privada PEM del manager.
- SSH_KNOWN_HOSTS: línea de conocido host para su IP pública; verificar huella con la clave pública SSH del servidor mediante consola segura antes de guardarla.
- DB_ROOT_PASSWORD, DB_USUARIO_PASSWORD, DB_RECETA_PASSWORD: contraseñas distintas y robustas. Mantenerlas si se reutilizan volúmenes.

**Repository variables**:
- AWS_REGION: región del lab.
- S3_BUCKET: nombre globalmente único y en minúsculas, p. ej. recetaya-eft-123456789012 (usar tu ID).
- LAMBDA_ROLE_ARN: ARN del rol autorizado para Lambda (consultar IAM/Academy, habitualmente LabRole). Debe permitir SQS ReceiveMessage/DeleteMessage/GetQueueAttributes, S3 PutObject y registros CloudWatch, además de asumir el rol mediante Lambda.
- SSH_HOST: IP pública vigente del manager.
- SSH_USER: ec2-user
- EC2_SG_ID: ID del SG del manager.
- DEPLOY_AWS: true (solo con nodos y configuración listos).

La cuenta/política del laboratorio debe permitir crear o actualizar recursos SQS, S3, Lambda y reglas temporales EC2, y pasar el rol a Lambda. Si recibe AccessDenied, no ampliar permisos por cuenta propia: revisar restricciones de Academy, rol y recursos permitidos con el docente. El script reutiliza recursos del mismo nombre. No usar un bucket con información de otros proyectos.

Ejecutar Actions → RecetaYa EFT - CI/CD → Run workflow en main. Verificar trabajos build-test, lambda-build y deploy. GHCR privado: el pipeline pasa autenticación a Swarm; si la imagen no se descarga al worker, revisar permisos de paquetes GHCR y logs del servicio. Si expiró el lab, actualizar las credenciales y SSH_HOST/SSH_KNOWN_HOSTS antes de reejecutar. No guardar claves en el repositorio.

## 4. Pruebas y evidencias
En manager:

```bash
docker node ls
docker stack services recetaya-eft
docker stack ps recetaya-eft
docker service logs --tail 50 recetaya-eft_msvc-receta
```

Desde PowerShell local (ajustar nombre de clave e IP):

```powershell
ssh -i "$HOME\Downloads\recetaya-eft.pem" -o ServerAliveInterval=30 -L 8081:127.0.0.1:8081 -L 8082:127.0.0.1:8082 ec2-user@IP_PUBLICA_MANAGER
```

Mantener la sesión y usar Postman con los endpoints localhost. El tráfico atraviesa el túnel hasta los servicios en AWS. Ejecutar peticiones de la colección en orden, capturar 201, 200, 400, 404, 409 y 202. El médico se valida por HTTP a través de la red overlay.

### Serverless
1. AWS SQS: comprobar la cola recetaya-eft-eventos y su métrica NumberOfMessagesSent.
2. Ejecutar POST /api/recetas/{id}/notificar con una receta existente (202).
3. En Lambda, revisar el trigger SQS activo y CloudWatch Logs (messageId procesado).
4. En S3, abrir recetas/{id}.json. Solo contiene tipo de evento e identificador. La misma clave se sobrescribe en reintentos; no es un historial de auditoría.
5. El mensaje desaparece de SQS al consumirse correctamente. No confundir cola vacía con ausencia de integración.

### Escalabilidad
En manager, ejecutar una prueba de carga con 1 réplica y luego otra con 2:
```bash
bash carga.sh http://127.0.0.1:8082/api/recetas 100 10
docker service scale recetaya-eft_msvc-receta=2
docker service ps recetaya-eft_msvc-receta
docker service ls
docker stats --no-stream
bash carga.sh http://127.0.0.1:8082/api/recetas 100 10
docker service scale recetaya-eft_msvc-receta=1
```
Copiar previamente scripts/carga.sh al manager con scp. Esperar 2/2 antes de medir; repetir pruebas para observar variabilidad. Escalado manual según carga medida, no autoescalado. No inventar mejoras de rendimiento: registrar métricas reales y comparar.

## 5. Cierre
Grabar evidencia real antes de acabar el lab. Detener instancias o eliminar únicamente los recursos propios cuando termines, si las reglas del lab lo permiten. No eliminar volúmenes con datos necesarios para la demo.
