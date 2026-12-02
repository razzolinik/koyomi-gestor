# Automatización con n8n

Los flujos leen la tabla `notificacion` con el usuario `n8n_notif`, que solo puede leerla y actualizar el
estado de cada envío. No llaman a la API ni ven los turnos. Los JSON no tienen credenciales.

| Archivo | Qué hace |
| --- | --- |
| [recordatorios-whatsapp.json](recordatorios-whatsapp.json) | Cada 5 minutos manda los recordatorios vencidos con la plantilla de WhatsApp Cloud API |
| [recordatorios-telegram.json](recordatorios-telegram.json) | Plan B: el mismo flujo con un bot de Telegram |
| [respuestas.json](respuestas.json) | Anota el "Confirmo" o "Cancelo" del cliente; la API lo aplica al turno |
| [google-calendar.json](google-calendar.json) | Crea, mueve y borra eventos en un calendario |

## Puesta en marcha

1. `docker compose up -d` y abrir <http://localhost:5678>.
2. Importar los JSON que se vayan a usar.
3. Crear la credencial Postgres: host `postgres`, base `turnos`, usuario `n8n_notif` y la clave
   `N8N_DB_PASSWORD` del `.env`. Asignarla a los nodos Postgres.
4. Completar los valores `COMPLETAR_...` y las credenciales de Meta, Telegram o Google.
5. Elegir el canal en Ajustes, Recordatorios, y activar los flujos.

La plantilla de WhatsApp se llama `recordatorio_turno` (categoría utilidad, idioma `es_AR`), con cinco
variables: nombre, servicio, para quién, negocio y cuándo. Lleva dos botones de respuesta rápida,
"Confirmo" y "Cancelo":

> Hola {{1}}, te recordamos el turno de {{2}} para {{3}} en {{4}}: {{5}}.

`respuestas.json` necesita una URL pública. Para la demo alcanza un túnel:
`cloudflared tunnel --url http://localhost:5678`, y pasarle esa URL a n8n en `WEBHOOK_URL`.

## Garantías

- La entrega es "al menos una vez": si n8n se corta entre el envío y la marca, el mensaje puede repetirse.
- Cada fila se toma con `FOR UPDATE SKIP LOCKED`, así dos corridas a la vez no mandan lo mismo.
- Tres intentos. Después queda en `ERROR`, con el detalle a la vista en el widget Recordatorios.
- Un recordatorio que quedó viejo porque n8n estuvo apagado no se manda fuera de hora.
