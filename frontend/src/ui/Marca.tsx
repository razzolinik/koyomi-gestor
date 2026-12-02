import { MARCA } from '../marca'

export function Marca({ className = '' }: { className?: string }) {
  return (
    <span className={`inline-flex items-center gap-2 ${className}`}>
      <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden>
        <path d="M3 5h18M3 12h18M3 19h10" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" />
        <circle cx="19" cy="19" r="2.8" fill="var(--acento)" />
      </svg>
      <span className="titulo text-xl">{MARCA}</span>
    </span>
  )
}
