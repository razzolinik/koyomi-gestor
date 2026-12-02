import { Component, type ReactNode } from 'react'
import { Boton } from './base'

/** Si una pantalla falla al dibujarse, se muestra esto en vez de una página en blanco. */
export class Limite extends Component<{ children: ReactNode }, { fallo: boolean }> {
  state = { fallo: false }
  static getDerivedStateFromError() { return { fallo: true } }
  render() {
    if (!this.state.fallo) return this.props.children
    return (
      <div role="alert" className="mx-auto grid max-w-md justify-items-start gap-3 p-8">
        <h1 className="titulo text-2xl">Esta pantalla no se pudo mostrar</h1>
        <p className="text-secundario">Lo que guardaste está a salvo. Probá de nuevo.</p>
        <Boton onClick={() => location.reload()}>Volver a cargar</Boton>
      </div>
    )
  }
}
