export class ErrorApi extends Error {
  constructor(
    readonly estado: number,
    readonly codigo: string,
    mensaje: string,
    readonly campos: Record<string, string> = {},
  ) {
    super(mensaje)
  }
}

function tokenCsrf(): string | null {
  const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)
  return m ? decodeURIComponent(m[1]) : null
}

type Opciones = { metodo?: string; cuerpo?: unknown; keepalive?: boolean }

export async function api<T = void>(ruta: string, { metodo = 'GET', cuerpo, keepalive }: Opciones = {}): Promise<T> {
  const cabeceras: Record<string, string> = {}
  if (cuerpo !== undefined) cabeceras['Content-Type'] = 'application/json'
  if (metodo !== 'GET') {
    if (!tokenCsrf()) await fetch('/api/auth/csrf', { credentials: 'same-origin' })
    cabeceras['X-XSRF-TOKEN'] = tokenCsrf() ?? ''
  }
  let r: Response
  try {
    r = await fetch('/api' + ruta, {
      method: metodo,
      headers: cabeceras,
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
      credentials: 'same-origin',
      keepalive,
    })
  } catch {
    throw new ErrorApi(0, 'SIN_CONEXION', 'No hay conexión con el servidor. Revisá internet y probá de nuevo.')
  }
  if (r.status === 204) return undefined as T
  const texto = await r.text()
  let datos: any = null
  try {
    datos = texto ? JSON.parse(texto) : null
  } catch {
    /* respuesta que no es JSON */
  }
  if (!r.ok) {
    throw new ErrorApi(r.status, datos?.codigo ?? 'ERROR', datos?.detail ?? 'Algo salió mal. Probá de nuevo.', datos?.campos)
  }
  return datos as T
}

export const post = <T = void>(ruta: string, cuerpo?: unknown) => api<T>(ruta, { metodo: 'POST', cuerpo })
export const put = <T = void>(ruta: string, cuerpo?: unknown) => api<T>(ruta, { metodo: 'PUT', cuerpo })
export const borrar = (ruta: string) => api(ruta, { metodo: 'DELETE' })

export const mensajeDe = (e: unknown) => (e instanceof Error ? e.message : 'Algo salió mal. Probá de nuevo.')
