# ms-consumidor-tickets

Microservicio Spring Boot 3 (Java 21) que consume de forma manual los eventos de creación de tickets desde RabbitMQ y los persiste en Oracle Autonomous Database.

## Cómo funciona
1. `ms-administracion-archivos` publica un mensaje JSON en `ticket.exchange` (`ticket.created` → `ticket.created.queue`) cada vez que se genera un ticket.
2. Al llamar `POST /messages/consume`, se vacían todos los mensajes pendientes de `ticket.created.queue` usando acks manuales:
   - **Mensaje normal:** se guarda en Oracle (`TICKET_MESSAGE`) y se confirma (ack).
   - **Mensaje que contiene `"error"` (sin distinguir mayúsculas):** se rechaza sin reencolar, por lo que RabbitMQ lo envía a `ticket.created.dlq` mediante `ticket.dlx` (no se guarda en Oracle).
   - **Fallo al escribir en Oracle:** el mensaje se devuelve a la cola (nack con requeue) y el proceso se detiene.

## Endpoints
Todos los endpoints, excepto `/actuator/health`, requieren un JWT válido de Microsoft Entra ID (`Authorization: Bearer <token>`).

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/messages/consume` | Vacía `ticket.created.queue` y devuelve `{ stored, sentToDlq, failed, remainingInQueue, detail }` |
| `GET` | `/actuator/health` | Health check (público) |

## Requisitos previos
- Java 21
- RabbitMQ (compartido con `ms-administracion-archivos`)
- Oracle Autonomous Database con wallet y la tabla `TICKET_MESSAGE` creada a partir de `src/main/resources/db/oracle-schema.sql`

## Variables de entorno
| Variable | Valor por defecto | Descripción |
|---|---|---|
| `TNS_ADMIN` | *(obligatoria)* | Ruta al directorio del wallet de Oracle ya descomprimido |
| `ORACLE_USER` | `ADMIN` | Usuario de la base de datos Oracle |
| `ORACLE_PASSWORD` | *(obligatoria)* | Contraseña de la base de datos Oracle |
| `RABBITMQ_HOST` | `localhost` | Host de RabbitMQ (`rabbitmq` en la red Docker `app-net`) |
| `RABBITMQ_PORT` | `5672` | Puerto AMQP de RabbitMQ |
| `RABBITMQ_USER` | `guest` | Usuario de RabbitMQ |
| `RABBITMQ_PASSWORD` | `guest` | Contraseña de RabbitMQ |

## Ejecución local y pruebas
```bash
# Ejecutar las pruebas unitarias
./mvnw clean test

# Ejecutar localmente (puerto 8081)
./mvnw spring-boot:run
```

## Despliegue con Docker y EC2
`.github/workflows/main.yml` construye y sube `${DOCKERHUB_USERNAME}/ms-consumidor-tickets:latest` y lo despliega en EC2 en el puerto `8081`, conectado a la red Docker compartida `app-net` junto con `my-app` y `rabbitmq`.

Secretos de GitHub requeridos: `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`, `EC2_SSH_KEY`, `USER_SERVER`, `EC2_HOST`, `ORACLE_USER`, `ORACLE_PASSWORD`, y opcionalmente `RABBITMQ_USER`, `RABBITMQ_PASSWORD`.
