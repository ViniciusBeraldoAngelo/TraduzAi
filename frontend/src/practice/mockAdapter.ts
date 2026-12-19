import type { PracticeAdapter } from './adapter'
import { initialRows, mockArticle } from './mockArticle'
import { mockCorrect } from './mockCorrect'

const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms))

/** Dados simulados do protótipo: o mesmo artigo de exemplo e a correção falsa. */
export function createMockAdapter(): PracticeAdapter {
  let practicedToday = 3
  return {
    prototype: true,
    storagePrefix: 'traduzai.prototype.draft',

    async loadSession(direction) {
      await wait(150)
      const rows = initialRows(direction)
      return {
        dailyGoal: { done: practicedToday + Object.values(rows).filter((r) => r.attempts.length > 0).length, goal: 10 },
        paragraphs: mockArticle.paragraphs.map((p) => ({
          id: p.id,
          sourceText: direction === 'EN_PT' ? p.en : p.pt,
          // parágrafo já corrigido não tem rascunho pendente
          draft: rows[p.id].status === 'corrected' ? '' : rows[p.id].draft,
          draftUpdatedAt: null,
          attempts: rows[p.id].attempts,
        })),
      }
    },

    async saveDraft() {
      await wait(500)
    },

    async correct(paragraphId, direction, text) {
      const paragraph = mockArticle.paragraphs.find((p) => p.id === paragraphId)!
      const correction = await mockCorrect(paragraph, direction, text)
      practicedToday += 1
      return { attempt: { text, correction }, dailyGoal: { done: practicedToday + 1, goal: 10 } }
    },

    async loadGlossary(direction) {
      await wait(150)
      return Object.fromEntries(
        mockArticle.paragraphs.map((p) => [p.id, direction === 'EN_PT' ? p.glossaryEn : p.glossaryPt]),
      )
    },

    async saveWord() {
      await wait(200)
    },
  }
}

export const mockMeta = {
  title: mockArticle.title,
  source: mockArticle.source,
  author: mockArticle.author,
  externalUrl: null,
}
