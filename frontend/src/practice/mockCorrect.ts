import { cannedErrors } from './mockArticle'
import type { Correction, Direction, PracticeParagraph } from './types'

/**
 * Correção simulada para o protótipo: reconhece os erros pré-cadastrados que aparecem no
 * texto e aponta omissão quando a tradução é bem mais curta que o original.
 */
export function mockCorrect(paragraph: PracticeParagraph, direction: Direction, text: string): Promise<Correction> {
  const lower = text.toLowerCase()
  const errors = (cannedErrors[direction][paragraph.id] ?? []).filter((e) => lower.includes(e.excerpt.toLowerCase()))

  const source = direction === 'EN_PT' ? paragraph.en : paragraph.pt
  const target = direction === 'EN_PT' ? paragraph.pt : paragraph.en
  const glossary = direction === 'EN_PT' ? paragraph.glossaryEn : paragraph.glossaryPt

  let score = 10 - errors.length * 1.5
  const tooShort = text.trim().length < source.length * 0.6
  const result = errors.map((e) => ({ ...e }))
  if (tooShort) {
    score -= 2.5
    result.push({
      type: 'MEANING',
      excerpt: '',
      correction: '',
      explanation: 'Parte do parágrafo original ficou sem tradução. Confira o final do trecho.',
    })
  }

  const correction: Correction = {
    score: Math.max(3, Math.round(score * 2) / 2),
    errors: result,
    suggested: target,
    vocabulary: glossary.slice(0, 2),
  }
  return new Promise((resolve) => setTimeout(() => resolve(correction), 1100))
}
