import { describe, expect, it } from 'vitest'
import { aE164, linkWhatsapp, telefonoLegible } from './telefono'

describe('teléfonos', () => {
  it.each([
    ['11 2233-4455', '+5491122334455'],
    ['011 15 2233 4455', '+5491122334455'],
    ['0351 15 234-5678', '+5493512345678'],
    ['+54 9 11 2233 4455', '+5491122334455'],
    ['5491122334455', '+5491122334455'],
    ['+598 99 123 456', '+59899123456'],
  ])('%s -> %s', (entrada, salida) => expect(aE164(entrada)).toBe(salida))

  it.each(['', '123', 'abc', '2233-4455'])('rechaza "%s"', (x) => expect(aE164(x)).toBeNull())

  it('se lee y se comparte', () => {
    expect(telefonoLegible('+5491122334455')).toBe('11 2233-4455')
    expect(linkWhatsapp('+5491122334455', 'Hola Ana & Beto')).toBe('https://wa.me/5491122334455?text=Hola%20Ana%20%26%20Beto')
  })
})
