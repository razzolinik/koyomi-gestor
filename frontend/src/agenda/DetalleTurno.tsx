import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Ban, CalendarArrowDown, CheckCheck, CircleCheck, DoorOpen, MessageCircle, Plus, UserX, Wallet } from 'lucide-react'
import { api, mensajeDe, put } from '../lib/api'
import { useNegocioListo, useRefrescarTurnos, useSesion } from '../lib/consultas'
import { pesos } from '../lib/dinero'
import { aPared, diaLargo, hora, horaDe } from '../lib/fechas'
import { linkWhatsapp, telefonoLegible } from '../lib/telefono'
import type { Espera, Turno } from '../lib/tipos'
import { avisar, avisarError } from '../ui/avisos'
import { Boton, Campo, Dialogo } from '../ui/base'
import { EtiquetaEstado, EtiquetaSenia } from '../ui/estados'
import { quienEs, useAcciones } from './acciones'
import type { Hueco } from './NuevoTurno'

type Props = { turno: Turno; alCerrar: () => void; alUsarHueco: (h: Hueco) => void }

export function DetalleTurno({ turno: t, alCerrar, alUsarHueco }: Props) {
  const n = useNegocioListo()
  const zona = n.zonaHoraria
  const gestiona = useSesion().data!.rol !== 'PROFESIONAL'
  const a = useAcciones()
  const refrescar = useRefrescarTurnos()
  const [notas, setNotas] = useState(t.notas ?? '')
  const [cancelando, setCancelando] = useState(false)
  const vigente = t.estado === 'PENDIENTE' || t.estado === 'CONFIRMADO'
  const inicio = aPared(t.inicio, zona)
  const mensaje = `Hola ${t.cliente.nombre.split(' ')[0]}, te escribimos de ${n.nombre} por el turno de ${t.servicio.nombre} del ${diaLargo(inicio)} a las ${horaDe(inicio)}.`

  async function guardarNotas() {
    try {
      await put(`/turnos/${t.id}/notas`, { notas })
      refrescar()
      avisar('Notas guardadas')
    } catch (e) {
      avisarError(mensajeDe(e))
    }
  }

  const cancelar = (motivo: 'CLIENTE' | 'NEGOCIO') => { a.cancelar(t, motivo); alCerrar() }

  return (
    <Dialogo titulo={quienEs(t)} alCerrar={alCerrar} lateral>
      <div className="grid gap-5">
        <div className="flex flex-wrap gap-2">
          <EtiquetaEstado estado={t.estado} />
          <EtiquetaSenia estado={t.senia.estado} />
        </div>
        <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1.5 [&_dt]:text-secundario">
          <dt>Cuándo</dt><dd className="first-letter:uppercase">{diaLargo(inicio)}, {horaDe(inicio)} a {hora(t.fin, zona)}</dd>
          <dt>Servicio</dt><dd>{t.servicio.nombre}</dd>
          <dt>Con</dt><dd>{t.profesional.nombre}</dd>
          <dt>{n.vocabulario.cliente ?? 'Cliente'}</dt>
          <dd><Link className="underline decoration-borde underline-offset-3 hover:decoration-current" to={`/clientes/${t.cliente.id}`}>{t.cliente.nombre}</Link>, {telefonoLegible(t.cliente.telefono)}</dd>
          {t.llegadaEn && <><dt>Llegó</dt><dd>{hora(t.llegadaEn, zona)}</dd></>}
          {t.origen === 'PUBLICO' && <><dt>Origen</dt><dd>Reserva online</dd></>}
          {t.senia.monto != null && t.senia.estado !== 'NO_REQUIERE' && (
            <><dt>Seña</dt><dd>{pesos(t.senia.monto)}{t.senia.venceEn && t.senia.estado === 'PENDIENTE' && `, vence a las ${hora(t.senia.venceEn, zona)}`}</dd></>
          )}
          {n.campos.filter((c) => c.destino === 'TURNO' && t.campos[c.clave] != null).map((c) => (
            <FilaDato key={c.clave} etiqueta={c.etiqueta} valor={String(t.campos[c.clave])} />
          ))}
        </dl>

        {vigente && (
          <div className="grid grid-cols-2 gap-2">
            {!t.llegadaEn && <Boton variante="marca" icono={<DoorOpen size={17} />} onClick={() => a.llego(t)}>Llegó</Boton>}
            {t.estado === 'CONFIRMADO' && <Boton variante={t.llegadaEn ? 'marca' : 'secundario'} icono={<CheckCheck size={17} />} onClick={() => a.atender(t).then((r) => r && alCerrar())}>Atendido</Boton>}
            {t.estado === 'CONFIRMADO' && !t.llegadaEn && <Boton icono={<UserX size={17} />} onClick={() => a.ausente(t).then((r) => r && alCerrar())}>Ausente</Boton>}
            {gestiona && t.estado === 'PENDIENTE' && <Boton icono={<CircleCheck size={17} />} onClick={() => a.confirmar(t)}>{t.senia.estado === 'PENDIENTE' ? 'Confirmar sin seña' : 'Confirmar'}</Boton>}
            {gestiona && <Boton variante="peligro" icono={<Ban size={17} />} onClick={() => setCancelando(!cancelando)} aria-expanded={cancelando}>Cancelar turno</Boton>}
          </div>
        )}
        {cancelando && (
          <div className="grid gap-2 rounded-sm bg-error-suave p-3">
            <p>¿Quién cancela?{t.senia.estado === 'PAGADA' && ` Si cancela el cliente con menos de ${n.seniaHorasDevolucion} h, pierde la seña.`}</p>
            <div className="flex flex-wrap gap-2">
              <Boton chico onClick={() => cancelar('CLIENTE')}>Avisó que no viene</Boton>
              <Boton chico onClick={() => cancelar('NEGOCIO')}>Cancelamos nosotros</Boton>
            </div>
          </div>
        )}
        {gestiona && vigente && t.senia.estado === 'PENDIENTE' && (
          <div className="grid gap-2 rounded-sm bg-lila-suave p-3">
            <p className="flex items-center gap-1.5 font-medium text-lila"><Wallet size={16} aria-hidden /> Cobrar seña de {pesos(t.senia.monto ?? 0)}</p>
            <div className="flex flex-wrap gap-2">
              <Boton chico onClick={() => a.cobrarSenia(t, 'EFECTIVO')}>Efectivo</Boton>
              <Boton chico onClick={() => a.cobrarSenia(t, 'TRANSFERENCIA')}>Transferencia</Boton>
            </div>
          </div>
        )}
        {gestiona && t.estado === 'CANCELADO' && <Sugerencias turno={t} alUsarHueco={alUsarHueco} />}

        <div className="flex flex-wrap gap-2">
          <a className="inline-flex min-h-8 items-center gap-1.5 rounded-sm border border-borde px-2.5 text-sm hover:bg-sage-suave" href={linkWhatsapp(t.cliente.telefono, mensaje)} target="_blank" rel="noreferrer"><MessageCircle size={16} aria-hidden /> WhatsApp</a>
          <a className="inline-flex min-h-8 items-center gap-1.5 rounded-sm border border-borde px-2.5 text-sm hover:bg-sage-suave" href={`/api/turnos/${t.id}/calendario.ics`}><CalendarArrowDown size={16} aria-hidden /> Calendario</a>
        </div>

        <div className="grid justify-items-start gap-2">
          <div className="w-full"><Campo etiqueta="Notas del turno">{(p) => <textarea {...p} className="entrada" rows={4} maxLength={2000} value={notas} onChange={(e) => setNotas(e.target.value)} />}</Campo></div>
          {notas !== (t.notas ?? '') && <Boton chico onClick={guardarNotas}>Guardar notas</Boton>}
        </div>
      </div>
    </Dialogo>
  )
}

function FilaDato({ etiqueta, valor }: { etiqueta: string; valor: string }) {
  return <><dt>{etiqueta}</dt><dd>{valor}</dd></>
}

function Sugerencias({ turno: t, alUsarHueco }: { turno: Turno; alUsarHueco: (h: Hueco) => void }) {
  const n = useNegocioListo()
  const { data } = useQuery({ queryKey: ['sugerencias', t.id], queryFn: () => api<Espera[]>(`/lista-espera/sugerencias?turnoId=${t.id}`) })
  const inicio = aPared(t.inicio, n.zonaHoraria)
  const hueco: Hueco = { inicio, profesionalId: t.profesional.id }
  return (
    <section className="grid gap-2">
      <h3 className="font-bold">Este horario quedó libre</h3>
      {data?.length === 0 && <p className="text-secundario">Nadie en la lista de espera puede en este horario.</p>}
      {!!data?.length && <p className="text-secundario">Le sirve a quienes están en lista de espera:</p>}
      <ul className="grid gap-1.5">
        {data?.map((e) => (
          <li key={e.id} className="flex items-center gap-2 rounded-sm border border-borde py-1.5 pr-1.5 pl-3">
            <span className="min-w-0 grow leading-tight"><b className="font-medium">{e.cliente}</b><span className="block truncate text-sm text-secundario">{e.servicio}{e.notas && ` · ${e.notas}`}</span></span>
            <a aria-label={`Ofrecerle por WhatsApp a ${e.cliente}`} title="Ofrecer por WhatsApp" className="grid size-8 place-items-center rounded-sm hover:bg-sage-suave" target="_blank" rel="noreferrer"
              href={linkWhatsapp(e.telefono, `Hola ${e.cliente.split(' ')[0]}, te escribimos de ${n.nombre}. Se liberó un turno el ${diaLargo(inicio)} a las ${horaDe(inicio)}. ¿Te sirve?`)}><MessageCircle size={16} /></a>
            <Boton chico onClick={() => alUsarHueco({ ...hueco, clienteId: e.clienteId, servicioId: e.servicioId, esperaId: e.id })}>Dar turno</Boton>
          </li>
        ))}
      </ul>
      <div><Boton chico icono={<Plus size={15} />} onClick={() => alUsarHueco(hueco)}>Dárselo a otra persona</Boton></div>
    </section>
  )
}
