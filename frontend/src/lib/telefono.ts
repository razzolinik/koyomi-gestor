/** Lleva un teléfono escrito a mano al formato E.164. Sin código de país asume Argentina (celular). */
export function aE164(texto: string): string | null {
  const t = texto.trim()
  const digitos = t.replace(/\D/g, '')
  if (!digitos) return null
  let r: string
  if (t.startsWith('+')) r = digitos
  else if (t.startsWith('00')) r = digitos.slice(2)
  else {
    let local = digitos
    if (local.startsWith('549') && local.length === 13) return '+' + local
    if (local.startsWith('54') && local.length === 12) return '+549' + local.slice(2)
    if (local.startsWith('0')) local = local.slice(1)
    // 11 15 2233-4455: el 15 va después de la característica (2 a 4 dígitos)
    if (local.length === 12) {
      for (const n of [2, 3, 4]) {
        if (local.slice(n, n + 2) === '15') {
          local = local.slice(0, n) + local.slice(n + 2)
          break
        }
      }
    }
    if (local.length !== 10) return null
    r = '549' + local
  }
  return /^[1-9]\d{7,14}$/.test(r) ? '+' + r : null
}

/** Para leer: +54 9 11 2233-4455 */
export function telefonoLegible(e164: string) {
  const ar = e164.match(/^\+549(11|\d{3})(\d{3,4})(\d{4})$/)
  return ar ? `${ar[1]} ${ar[2]}-${ar[3]}` : e164
}

/** Link wa.me: abre WhatsApp con el mensaje armado. No usa la API, así que es gratis. */
export const linkWhatsapp = (e164: string, mensaje: string) =>
  `https://wa.me/${e164.slice(1)}?text=${encodeURIComponent(mensaje)}`
