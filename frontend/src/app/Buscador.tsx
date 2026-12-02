import { useDeferredValue, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useBuscarClientes } from '../lib/consultas'
import { telefonoLegible } from '../lib/telefono'
import { Dialogo } from '../ui/base'

/** Ctrl + K: por nombre, teléfono o nombre de la mascota. */
export function Buscador({ alCerrar }: { alCerrar: () => void }) {
  const [q, setQ] = useState('')
  const [indice, setIndice] = useState(0)
  const texto = useDeferredValue(q.trim())
  const { data = [], isFetching } = useBuscarClientes(texto, texto.length > 1)
  const ir = useNavigate()
  const lista = texto.length > 1 ? data.slice(0, 8) : []
  const abrir = (id: number) => { alCerrar(); ir(`/clientes/${id}`) }

  return (
    <Dialogo titulo="Buscar" alCerrar={alCerrar}>
      <input
        autoFocus
        className="entrada"
        placeholder="Nombre, teléfono o mascota"
        aria-label="Buscar"
        role="combobox"
        aria-expanded={lista.length > 0}
        aria-controls="resultados"
        aria-activedescendant={lista[indice] ? `r${lista[indice].id}` : undefined}
        value={q}
        onChange={(e) => { setQ(e.target.value); setIndice(0) }}
        onKeyDown={(e) => {
          if (e.key === 'ArrowDown') { e.preventDefault(); setIndice((i) => Math.min(i + 1, lista.length - 1)) }
          if (e.key === 'ArrowUp') { e.preventDefault(); setIndice((i) => Math.max(i - 1, 0)) }
          if (e.key === 'Enter' && lista[indice]) abrir(lista[indice].id)
        }}
      />
      <ul id="resultados" role="listbox" aria-label="Resultados" className="mt-3 grid gap-0.5">
        {lista.map((c, i) => (
          <li key={c.id} id={`r${c.id}`} role="option" aria-selected={i === indice} onClick={() => abrir(c.id)} onMouseMove={() => setIndice(i)}
            className="flex cursor-pointer items-baseline justify-between gap-3 rounded-sm px-3 py-2 aria-selected:bg-sage-suave">
            <span className="min-w-0">
              <b className="font-medium">{c.nombre}</b>
              {c.atendidos.length > 0 && <span className="text-secundario"> · {c.atendidos.map((a) => a.nombre).join(', ')}</span>}
            </span>
            <span className="shrink-0 text-sm text-secundario">{telefonoLegible(c.telefono)}</span>
          </li>
        ))}
      </ul>
      {texto.length > 1 && !lista.length && !isFetching && <p className="p-3 text-secundario">Nadie coincide con “{texto}”.</p>}
      {texto.length <= 1 && <p className="p-3 text-sm text-secundario">Escribí al menos dos letras.</p>}
    </Dialogo>
  )
}
