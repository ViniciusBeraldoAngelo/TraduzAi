export type Direction = 'EN_PT' | 'PT_EN'

export type ErrorType =
  | 'VERB_TENSE'
  | 'PREPOSITION'
  | 'FALSE_COGNATE'
  | 'WORD_ORDER'
  | 'ARTICLE'
  | 'AGREEMENT'
  | 'VOCABULARY'
  | 'SPELLING'
  | 'MEANING'
  | 'OTHER'

export interface GlossaryEntry {
  term: string
  translation: string
}

export interface PracticeError {
  type: ErrorType
  /** Trecho da tradução do usuário onde está o erro. */
  excerpt: string
  correction: string
  /** Explicação sempre em português. */
  explanation: string
}

export interface Correction {
  score: number
  errors: PracticeError[]
  suggested: string
  vocabulary: GlossaryEntry[]
}

export interface Attempt {
  /** Id da tentativa no servidor (ausente no protótipo). */
  id?: number
  text: string
  correction: Correction
}

export interface PracticeParagraph {
  id: number
  en: string
  /** Tradução para o português feita pela IA (usada no modo PT→EN). */
  pt: string
  glossaryEn: GlossaryEntry[]
  glossaryPt: GlossaryEntry[]
}

export type RowStatus = 'editing' | 'correcting' | 'corrected'

export interface RowState {
  draft: string
  status: RowStatus
  attempts: Attempt[]
}
