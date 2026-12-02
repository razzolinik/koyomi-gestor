# Koyomi

Sistema de turnos para cualquier negocio que atienda con agenda: veterinarias, peluquerías, estética y más.
Koyomi (暦) es "calendario" en japonés.

Agenda del día por profesional, reserva online con seña, panel de widgets, lista de espera, recordatorios por
WhatsApp con n8n y varios negocios en la misma app con sus datos separados.

## Probarlo

**Con Docker:**

```bash
cp .env.example .env   # completar las claves y JWT_SECRETO
docker compose --profile app up --build
```

Front en <http://localhost:5173>, n8n en <http://localhost:5678>.

**Sin Docker** (Java 21 o superior y Node 24). Los tests y el modo desarrollo levantan un Postgres embebido:

```bash
cd backend  && ./mvnw spring-boot:test-run   # API en :8080, con datos de demo
cd frontend && npm install && npm run dev    # front en :5173
```

Cuentas de la veterinaria ficticia, todas con la clave `demo-turnos-2026`:

| Cuenta | Rol |
| --- | --- |
| `demo@vetesanroque.example` | Administración |
| `recepcion@vetesanroque.example` | Recepción |
| `paula@vetesanroque.example` | Profesional |

Reserva online: <http://localhost:5173/reservar/vete-san-roque>. Documentación de la API: <http://localhost:8080/swagger>.

## Capas

```mermaid
flowchart TB
    F["React + TypeScript"] -->|"REST + SSE, cookie HttpOnly"| C["Controllers y DTOs"]
    C --> S["Services: reglas, permisos, eventos"]
    S --> R["Repositories (JPA)"]
    R --> P[("PostgreSQL")]
    P -.->|"tabla notificacion (outbox)"| N["n8n"]
    N --> W["WhatsApp / Telegram / Google Calendar"]
    S --> M["Mercado Pago"]
    M -->|"webhook firmado"| C
```

Cada capa llama solo a la de abajo. n8n nunca toca la API.

## Decisiones

**Dos turnos no se pisan porque la base no lo deja.** Una validación en el código tiene una ventana entre
"miro si está libre" y "guardo". La restricción `EXCLUDE USING gist` de
[V2](backend/src/main/resources/db/migration/V2__turno_sin_superposicion.sql) no: con veinte pedidos a la vez
entra uno ([test](backend/src/test/java/com/kiki/turnos/SuperposicionTest.java)).

**Outbox para los recordatorios.** Se guardan en la misma transacción que el turno. Si n8n está apagado no se
pierde nada, y la app nunca conoce los tokens de Meta ni de Google.

**Los datos de cada negocio se separan en dos lugares.** El `negocio_id` sale siempre de la sesión, y las claves
foráneas compuestas impiden mezclar filas de dos negocios aunque un query esté mal.

**Los campos por rubro son JSONB con definición.** Cada negocio define los suyos; el back los valida contra esa
definición.

**"Deshacer" una cancelación espera antes de mandar el pedido.** Cancelado es un estado final, así que el front
demora 6 segundos el envío. Si se cierra la pestaña, sale igual.

## Dónde está cada patrón

| Patrón | Para qué | Clase |
| --- | --- | --- |
| State | Transiciones de un turno | [`EstadoTurno`](backend/src/main/java/com/kiki/turnos/turno/EstadoTurno.java) |
| Strategy | Cómo se ofrecen los horarios | [`PoliticaDisponibilidad`](backend/src/main/java/com/kiki/turnos/turno/PoliticaDisponibilidad.java) |
| Strategy | Canal del recordatorio | [`CanalNotificacion`](backend/src/main/java/com/kiki/turnos/notificacion/CanalNotificacion.java) |
| Strategy | Mercado Pago o pago simulado | [`PasarelaPago`](backend/src/main/java/com/kiki/turnos/pago/PasarelaPago.java) |
| Observer | Reacciones a un cambio de turno | [`EventosTurno`](backend/src/main/java/com/kiki/turnos/turno/EventosTurno.java), [`NotificacionListener`](backend/src/main/java/com/kiki/turnos/notificacion/NotificacionListener.java) |
| Factory | Configuración inicial por rubro | [`PresetRubroFactory`](backend/src/main/java/com/kiki/turnos/negocio/PresetRubroFactory.java) |
| Registry | Widgets del panel | [`registro.tsx`](frontend/src/panel/registro.tsx) |
| Repository y DTO | Acceso a datos y contrato de la API | en cada paquete |

## Seguridad

- Sesión en cookie `HttpOnly` y `SameSite`, con CSRF activo y límite de intentos de ingreso y de reserva.
- Permisos por rol en los services; un profesional ve solo su agenda.
- Dos usuarios de base: `app_turnos`, que no puede cambiar el esquema ni reescribir la auditoría, y `n8n_notif`,
  que solo lee `notificacion` y actualiza el estado de cada envío ([permisos](backend/src/main/resources/db/migration/R__permisos.sql)).
- El monto de la seña lo calcula el back. El aviso de Mercado Pago se valida por firma, se consulta el pago a la
  API y se procesa una sola vez.
- CAPTCHA (Cloudflare Turnstile) en la reserva pública.
- El perfil `prod` no arranca con el pago simulado.

## Tests

```bash
cd backend  && ./mvnw verify    # con Docker usa Testcontainers; si no, Postgres embebido
cd frontend && npm test
```

Cubren la superposición con pedidos simultáneos, la separación entre negocios, los permisos, la seña completa,
el webhook repetido y que las consultas de n8n funcionen con los permisos de su usuario.

## Automatización

Los flujos de n8n, sin credenciales, están en [`automatizacion/`](automatizacion/README.md).

## Pendiente

- Deploy del front y del back (en `frontend/vercel.json` falta la URL del back).
- Probar con cuentas reales de Mercado Pago, Meta, Google y Turnstile.
- Hoy hay una sola cuenta de Mercado Pago por instalación. Para cobrar en la de cada negocio falta su OAuth.
