import type { GlossaryEntry } from './types'

interface HelpTextProps {
  text: string
  glossary: GlossaryEntry[]
  enabled: boolean
  onLookup: (term: string) => void
}

function escapeRegExp(value: string) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

/**
 * Texto original. Com o modo ajuda ligado, os termos do glossário ficam marcados e
 * mostram a tradução ao passar o mouse, ao focar com o teclado ou ao tocar.
 * Expressões mais longas têm prioridade sobre palavras soltas.
 */
export function HelpText({ text, glossary, enabled, onLookup }: HelpTextProps) {
  if (!enabled || glossary.length === 0) {
    return <p className="source-text">{text}</p>
  }

  const byTerm = new Map(glossary.map((entry) => [entry.term.toLowerCase(), entry]))
  const terms = [...glossary].sort((a, b) => b.term.length - a.term.length).map((e) => escapeRegExp(e.term))
  const pattern = new RegExp(`(?<![\\p{L}])(${terms.join('|')})(?![\\p{L}])`, 'giu')

  const parts: { text: string; entry?: GlossaryEntry }[] = []
  let last = 0
  for (const match of text.matchAll(pattern)) {
    const index = match.index ?? 0
    if (index > last) parts.push({ text: text.slice(last, index) })
    parts.push({ text: match[0], entry: byTerm.get(match[0].toLowerCase()) })
    last = index + match[0].length
  }
  if (last < text.length) parts.push({ text: text.slice(last) })

  return (
    <p className="source-text">
      {parts.map((part, i) =>
        part.entry ? (
          <span
            key={i}
            className="help-term"
            tabIndex={0}
            onMouseEnter={() => onLookup(part.entry!.term)}
            onFocus={() => onLookup(part.entry!.term)}
          >
            {part.text}
            <span className="help-tip" role="tooltip">
              {part.entry.translation}
            </span>
          </span>
        ) : (
          <span key={i}>{part.text}</span>
        ),
      )}
    </p>
  )
}
