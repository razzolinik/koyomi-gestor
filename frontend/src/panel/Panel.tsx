import { useMemo, useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import GridLayout, { useContainerWidth, type Layout } from 'react-grid-layout'
import { Check, GripVertical, Pencil, Plus, RotateCcw, X } from 'lucide-react'
import 'react-grid-layout/css/styles.css'
import './panel.css'
import { api, borrar, mensajeDe, put } from '../lib/api'
import { useSesion } from '../lib/consultas'
import { avisar, avisarError } from '../ui/avisos'
import { Boton, BotonIcono, Cargando, Vacio } from '../ui/base'
import type { Rol } from '../lib/tipos'
import { porDefecto, widget, widgetsDe, type Pieza } from './registro'

type Guardada = Omit<Pieza, 'i'> & { id: string }

export default function Panel() {
  const rol = useSesion().data!.rol
  const guardada = useQuery({ queryKey: ['panel'], queryFn: () => api<Guardada[]>('/panel'), staleTime: Infinity })
  const base = useMemo(() => {
    const propias = guardada.data?.map(({ id, ...r }) => ({ i: id, ...r })).filter((p) => widget(p.i)?.roles.includes(rol))
    return propias?.length ? propias : porDefecto(rol)
  }, [guardada.data, rol])
  if (guardada.isPending) return <Cargando />
  // Si no se pudo leer la disposición guardada, se usa la de fábrica.
  return <Grilla base={base} rol={rol} />
}

function Grilla({ base, rol }: { base: Pieza[]; rol: Rol }) {
  const qc = useQueryClient()
  // Mide el contenedor al montarse: por eso es un componente aparte, sin pantallas de carga adentro.
  const { width, containerRef, mounted } = useContainerWidth({ measureBeforeMount: true })
  const [piezas, setPiezas] = useState(base)
  const [editando, setEditando] = useState(false)

  const faltan = widgetsDe(rol).filter((w) => !piezas.some((p) => p.i === w.id))
  const chico = width < 720

  async function guardar() {
    setEditando(false)
    const disposicion = piezas.map(({ i, x, y, w, h }) => ({ id: i, x, y, w, h }))
    try {
      await put('/panel', { disposicion })
      qc.setQueryData(['panel'], disposicion)
      avisar('Panel guardado')
    } catch (e) {
      avisarError(mensajeDe(e))
    }
  }

  async function restablecer() {
    await borrar('/panel').catch(() => {})
    qc.setQueryData(['panel'], [])
    setPiezas(porDefecto(rol))
    setEditando(false)
  }

  function agregar(id: string) {
    const d = widget(id)!
    const y = Math.max(0, ...piezas.map((p) => p.y + p.h))
    setPiezas([...piezas, { i: id, x: 0, y, w: d.w, h: d.h }])
  }

  const alCambiar = (l: Layout) => {
    if (editando) setPiezas(l.map(({ i, x, y, w, h }) => ({ i, x, y, w, h })))
  }

  const tarjeta = (p: Pieza) => {
    const d = widget(p.i)!
    return (
      <section key={p.i} className="tarjeta flex flex-col overflow-hidden" aria-label={d.titulo}>
        <header className={`flex min-h-11 items-center gap-1 px-4 ${editando ? 'asa cursor-grab bg-sage-suave pr-1' : ''}`}>
          {editando && <GripVertical size={16} aria-hidden className="-ml-1.5 text-secundario" />}
          <h2 className="grow font-bold">{d.titulo}</h2>
          {editando && <BotonIcono etiqueta={`Quitar ${d.titulo}`} className="no-arrastrar" onClick={() => setPiezas(piezas.filter((x) => x.i !== p.i))}><X size={17} /></BotonIcono>}
        </header>
        <div className={`min-h-0 grow overflow-y-auto px-4 pb-3 ${editando ? 'pointer-events-none opacity-70' : ''}`}><d.Componente /></div>
      </section>
    )
  }

  return (
    <div className="grid grid-cols-[minmax(0,1fr)] gap-4">
      <div className="flex flex-wrap items-center gap-2">
        <h1 className="titulo mr-auto text-2xl">Panel</h1>
        {editando ? (
          <>
            {faltan.length > 0 && (
              <select className="entrada w-auto!" aria-label="Agregar widget" value="" onChange={(e) => e.target.value && agregar(e.target.value)}>
                <option value="">Agregar widget…</option>
                {faltan.map((w) => <option key={w.id} value={w.id}>{w.titulo}</option>)}
              </select>
            )}
            <Boton variante="suave" icono={<RotateCcw size={16} />} onClick={restablecer}>Como venía</Boton>
            <Boton variante="principal" icono={<Check size={17} />} onClick={guardar}>Guardar panel</Boton>
          </>
        ) : !chico && <Boton icono={<Pencil size={16} />} onClick={() => setEditando(true)}>Editar panel</Boton>}
      </div>
      <div ref={containerRef as React.RefObject<HTMLDivElement>} className={editando ? 'panel-editando' : ''}>
        {piezas.length === 0 && <div className="tarjeta"><Vacio accion={!editando && <Boton icono={<Plus size={16} />} onClick={() => setEditando(true)}>Agregar widgets</Boton>}>El panel está vacío.</Vacio></div>}
        {mounted && (chico ? (
          <div className="grid gap-3">{[...piezas].sort((a, b) => a.y - b.y || a.x - b.x).map((p) => <div key={p.i} className="grid max-h-112">{tarjeta(p)}</div>)}</div>
        ) : (
          <GridLayout
            width={width}
            layout={piezas.map((p) => ({ ...p, minW: widget(p.i)!.minW, minH: widget(p.i)!.minH }))}
            gridConfig={{ cols: 12, rowHeight: 30, margin: [14, 14], containerPadding: [0, 0] }}
            dragConfig={{ enabled: editando, handle: '.asa', cancel: '.no-arrastrar' }}
            resizeConfig={{ enabled: editando }}
            onLayoutChange={alCambiar}
          >
            {piezas.map((p) => <div key={p.i} className="grid">{tarjeta(p)}</div>)}
          </GridLayout>
        ))}
      </div>
    </div>
  )
}
