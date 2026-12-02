import { useEffect, useRef } from 'react'

const CLAVE = import.meta.env.VITE_TURNSTILE_SITE_KEY
export const HAY_CAPTCHA = !!CLAVE

/** Cloudflare Turnstile. Sin clave configurada (desarrollo) no se muestra. */
export function Captcha({ alResolver }: { alResolver: (token: string) => void }) {
  const ref = useRef<HTMLDivElement>(null)
  const avisar = useRef(alResolver)
  avisar.current = alResolver
  useEffect(() => {
    if (!CLAVE) return
    let id: string | undefined
    let vivo = true
    const w = window as any
    const dibujar = () => {
      if (!vivo || !ref.current) return
      id = w.turnstile.render(ref.current, {
        sitekey: CLAVE, language: 'es',
        callback: (t: string) => avisar.current(t),
        'expired-callback': () => avisar.current(''),
      })
    }
    if (w.turnstile) dibujar()
    else {
      const s = document.createElement('script')
      s.src = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit'
      s.async = true
      s.onload = dibujar
      document.head.append(s)
    }
    return () => {
      vivo = false
      if (id) w.turnstile?.remove(id)
    }
  }, [])
  return CLAVE ? <div ref={ref} /> : null
}
