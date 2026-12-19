import {
  getGlossary,
  getPracticeSession,
  saveArticleDraft,
  saveDraft,
  saveVocabulary,
  submitArticleAttempt,
  submitAttempt,
} from '../api/practice'
import type { ApiAttempt } from '../api/practice'
import type { PracticeAdapter } from './adapter'
import type { Attempt, ErrorType } from './types'

function toAttempt(attempt: ApiAttempt): Attempt {
  return {
    id: attempt.id,
    text: attempt.text,
    correction: {
      score: attempt.score,
      errors: attempt.errors.map((e) => ({ ...e, type: e.type as ErrorType })),
      suggested: attempt.suggestedTranslation,
      vocabulary: attempt.vocabulary,
    },
  }
}

/** Liga a tela de prática à API do back-end. */
export function createApiAdapter(articleId: number): PracticeAdapter {
  return {
    prototype: false,
    storagePrefix: `traduzai.draft.${articleId}`,

    async loadSession(direction) {
      const session = await getPracticeSession(articleId, direction)
      return {
        dailyGoal: session.dailyGoal,
        paragraphs: session.paragraphs.map((p) => ({
          id: p.id,
          sourceText: p.sourceText,
          draft: p.draft ?? '',
          draftUpdatedAt: p.draftUpdatedAt,
          attempts: p.attempts.map(toAttempt),
        })),
        wholeArticle: {
          draft: session.wholeArticle.draft ?? '',
          draftUpdatedAt: session.wholeArticle.draftUpdatedAt,
          attempts: session.wholeArticle.attempts.map(toAttempt),
        },
      }
    },

    async saveDraft(paragraphId, direction, text) {
      await saveDraft(paragraphId, direction, text)
    },

    async correct(paragraphId, direction, text, helpUsed) {
      const result = await submitAttempt(paragraphId, direction, text, helpUsed)
      return { attempt: toAttempt(result.attempt), dailyGoal: result.dailyGoal }
    },

    async saveArticleDraft(direction, text) {
      await saveArticleDraft(articleId, direction, text)
    },

    async correctArticle(direction, text, helpUsed) {
      const result = await submitArticleAttempt(articleId, direction, text, helpUsed)
      return { attempt: toAttempt(result.attempt), dailyGoal: result.dailyGoal }
    },

    async loadGlossary(direction) {
      const glossary = await getGlossary(articleId, direction === 'EN_PT' ? 'EN' : 'PT')
      return Object.fromEntries(glossary.map((g) => [g.paragraphId, g.terms]))
    },

    async saveWord(entry, attemptId) {
      await saveVocabulary(entry.term, entry.translation, attemptId)
    },
  }
}
