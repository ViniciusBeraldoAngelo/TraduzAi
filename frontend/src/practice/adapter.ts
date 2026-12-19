import type { Attempt, Direction, GlossaryEntry } from './types'

export interface DailyGoalState {
  done: number
  goal: number
}

export interface SessionParagraph {
  id: number
  sourceText: string
  draft: string
  /** Quando o rascunho foi salvo no servidor (ISO), para comparar com a cópia local. */
  draftUpdatedAt: string | null
  attempts: Attempt[]
}

/** Rascunho e tentativas do modo artigo inteiro. */
export interface WholeArticleState {
  draft: string
  draftUpdatedAt: string | null
  attempts: Attempt[]
}

export interface Session {
  paragraphs: SessionParagraph[]
  wholeArticle: WholeArticleState
  dailyGoal: DailyGoalState
}

export interface ArticleMeta {
  title: string
  source: string
  author: string | null
  externalUrl: string | null
}

/**
 * De onde a tela de prática tira e para onde manda os dados. O protótipo usa uma versão
 * simulada; a tela real usa a API. A interface da tela é a mesma nos dois casos.
 */
export interface PracticeAdapter {
  prototype: boolean
  /** Prefixo das chaves de rascunho guardadas no navegador. */
  storagePrefix: string
  loadSession(direction: Direction): Promise<Session>
  saveDraft(paragraphId: number, direction: Direction, text: string): Promise<void>
  correct(
    paragraphId: number,
    direction: Direction,
    text: string,
    helpUsed: number,
  ): Promise<{ attempt: Attempt; dailyGoal: DailyGoalState }>
  saveArticleDraft(direction: Direction, text: string): Promise<void>
  /** Corrige o artigo inteiro de uma vez: uma nota só. */
  correctArticle(
    direction: Direction,
    text: string,
    helpUsed: number,
  ): Promise<{ attempt: Attempt; dailyGoal: DailyGoalState }>
  loadGlossary(direction: Direction): Promise<Record<number, GlossaryEntry[]>>
  saveWord(entry: GlossaryEntry, attemptId?: number): Promise<void>
}
