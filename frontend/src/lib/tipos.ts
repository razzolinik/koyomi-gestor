export type Rol = 'ADMIN' | 'RECEPCION' | 'PROFESIONAL'
export type EstadoTurno = 'PENDIENTE' | 'CONFIRMADO' | 'ATENDIDO' | 'AUSENTE' | 'CANCELADO'
export type EstadoSenia = 'NO_REQUIERE' | 'PENDIENTE' | 'PAGADA' | 'DEVUELTA' | 'PERDIDA'
export type MedioPago = 'MERCADO_PAGO' | 'EFECTIVO' | 'TRANSFERENCIA'
export type Acento = 'TERRACOTA' | 'AZUL' | 'PETROLEO' | 'GRAFITO'

export interface Sesion { id: number; nombre: string; email: string; rol: Rol; profesionalId: number | null }

export type TipoCampo = 'TEXTO' | 'TEXTO_LARGO' | 'NUMERO' | 'FECHA' | 'OPCION' | 'PROFESIONAL'
export type DestinoCampo = 'CLIENTE' | 'ATENDIDO' | 'TURNO'
export interface CampoDef {
  clave: string
  etiqueta: string
  tipo: TipoCampo
  destino: DestinoCampo
  opciones: string[] | null
  obligatorio: boolean
  publico: boolean
}
export type Campos = Record<string, unknown>

export interface Preset {
  rubro: string
  nombre: string
  descripcion: string
  servicios: { nombre: string; duracionMin: number }[]
  campos: CampoDef[]
}

export interface Negocio {
  id: number
  nombre: string
  rubro: string
  telefono: string | null
  zonaHoraria: string
  slug: string
  vocabulario: Record<string, string>
  campos: CampoDef[]
  usaAtendido: boolean
  acento: Acento
  reservaOnline: boolean
  politicaDisponibilidad: 'FIJA' | 'DURACION'
  intervaloMin: number
  anticipacionMinHoras: number
  anticipacionMaxDias: number
  recordatoriosActivos: boolean
  recordatorio24h: boolean
  recordatorio2h: boolean
  canal: 'WHATSAPP' | 'TELEGRAM'
  googleCalendar: boolean
  seniaVenceMin: number
  seniaHorasDevolucion: number
  configurado: boolean
}

export interface Profesional {
  id: number
  nombre: string
  color: string
  activo: boolean
  tieneUsuario: boolean
  servicios: number[]
}

export interface Servicio {
  id: number
  nombre: string
  duracionMin: number
  margenMin: number
  precio: number | null
  pideSenia: boolean
  seniaTipo: 'FIJO' | 'PORCENTAJE' | null
  seniaValor: number | null
  montoSenia: number
  reservableOnline: boolean
  activo: boolean
}

export interface Franja { diaSemana: number; desde: string; hasta: string }
export interface Horario extends Franja { profesionalId: number | null }
export interface Bloqueo { id: number; profesionalId: number | null; inicio: string; fin: string; motivo: string | null }

export interface Atendido { id: number; nombre: string; campos: Campos }
export interface Cliente {
  id: number
  nombre: string
  telefono: string
  email: string | null
  aceptaWhatsapp: boolean
  campos: Campos
  notas: string | null
  atendidos: Atendido[]
}

export interface Ref { id: number; nombre: string }
export interface Turno {
  id: number
  inicio: string
  fin: string
  estado: EstadoTurno
  llegadaEn: string | null
  origen: 'RECEPCION' | 'PUBLICO'
  notas: string | null
  campos: Campos
  profesional: Ref
  servicio: Ref
  cliente: Ref & { telefono: string }
  atendido: Ref | null
  senia: { estado: EstadoSenia; monto: number | null; medio: MedioPago | null; venceEn: string | null }
}

export interface Espera {
  id: number
  clienteId: number
  cliente: string
  telefono: string
  servicioId: number
  servicio: string
  profesionalId: number | null
  dias: number[]
  desde: string | null
  hasta: string | null
  validaHasta: string | null
  notas: string | null
}

export interface Usuario { id: number; nombre: string; email: string; rol: Rol; activo: boolean; pendiente: boolean }
