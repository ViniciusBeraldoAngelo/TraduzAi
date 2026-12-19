import { useState } from 'react'

import { useI18n } from '../i18n/context'
import type { MessageKey } from '../i18n/messages'
import type { Attempt, GlossaryEntry, PracticeError } from './types'

interface CorrectionViewProps {
  attempt: Attempt
  previousScores: number[]
  savedWords: Set<string>
  /** Termos já salvos, em minúsculas. */
  onSaveWord: (entry: GlossaryEntry) => void
  onRetry: () => void
}

interface Segment {
  text: string
  errorIndex?: number
}

/** Divide o texto do usuário em trechos, marcando os erros encontrados (sem sobreposição). */
function segmentText(text: string, errors: PracticeError[]): { segments: Segment[]; unplaced: number[] } {
  const lower = text.toLowerCase()
  const ranges: { start: number; end: number; errorIndex: number }[] = []
  const unplaced: number[] = []

  errors.forEach((error, errorIndex) => {
    const start = error.excerpt ? lower.indexOf(error.excerpt.toLowerCase()) : -1
    const end = start + error.excerpt.length
    if (start < 0 || ranges.some((r) => start < r.end && end > r.start)) {
      unplaced.push(errorIndex)
    } else {
      ranges.push({ start, end, errorIndex })
    }
  })
  ranges.sort((a, b) => a.start - b.start)

  const segments: Segment[] = []
  let cursor = 0
  for (const range of ranges) {
    if (range.start > cursor) segments.push({ text: text.slice(cursor, range.start) })
    segments.push({ text: text.slice(range.start, range.end), errorIndex: range.errorIndex })
    cursor = range.end
  }
  if (cursor < text.length) segments.push({ text: text.slice(cursor) })
  return { segments, unplaced }
}

function scoreClass(score: number) {
  if (score >= 8) return 'score good'
  if (score >= 6) return 'score ok'
  return 'score low'
}

export function CorrectionView({ attempt, previousScores, savedWords, onSaveWord, onRetry }: CorrectionViewProps) {
  const { t, number } = useI18n()
  const [openError, setOpenError] = useState<number | null>(null)
  const { correction } = attempt
  const { segments, unplaced } = segmentText(attempt.text, correction.errors)

  const errorDetail = (index: number) => {
    const error = correction.errors[index]
    return (
      <div className="error-detail" key={index}>
        <span className="error-type">{t(`error.${error.type}` as MessageKey)}</span>
        {error.correction && (
          <span className="error-fix">
            {error.excerpt && <s>{error.excerpt}</s>} → {error.correction}
          </span>
        )}
        <p>{error.explanation}</p>
      </div>
    )
  }

  return (
    <div className="correction">
      <div className="correction-head">
        <span className={scoreClass(correction.score)}>
          {t('practice.score')} {number(correction.score)}
        </span>
        {previousScores.length > 0 && (
          <span className="attempts-trail">
            {t('practice.attempts')}: {[...previousScores, correction.score].map((s) => number(s)).join(' → ')}
          </span>
        )}
      </div>

      <p className="marked-text">
        {segments.map((segment, i) =>
          segment.errorIndex === undefined ? (
            <span key={i}>{segment.text}</span>
          ) : (
            <button
              key={i}
              type="button"
              className={openError === segment.errorIndex ? 'err-mark open' : 'err-mark'}
              aria-expanded={openError === segment.errorIndex}
              onClick={() => setOpenError(openError === segment.errorIndex ? null : segment.errorIndex!)}
            >
              {segment.text}
            </button>
          ),
        )}
      </p>

      {openError !== null && errorDetail(openError)}
      {unplaced.map((index) => errorDetail(index))}

      <p className="hint">
        {correction.errors.length === 0
          ? t('practice.noErrors')
          : t('practice.errorsFound', { n: correction.errors.length })}
      </p>

      <details className="fold">
        <summary>{t('practice.suggested')}</summary>
        <p>{correction.suggested}</p>
      </details>

      {correction.vocabulary.length > 0 && (
        <details className="fold">
          <summary>{t('practice.newVocab', { n: correction.vocabulary.length })}</summary>
          <ul className="vocab-list">
            {correction.vocabulary.map((word) => (
              <li key={word.term}>
                <span>
                  <strong>{word.term}</strong>: {word.translation}
                </span>
                <button
                  type="button"
                  className="link-button"
                  disabled={savedWords.has(word.term.toLowerCase())}
                  onClick={() => onSaveWord(word)}
                >
                  {savedWords.has(word.term.toLowerCase()) ? t('practice.wordSaved') : t('practice.saveWord')}
                </button>
              </li>
            ))}
          </ul>
        </details>
      )}

      <div className="row-actions">
        <button type="button" className="secondary" onClick={onRetry}>
          {t('practice.retry')}
        </button>
      </div>
    </div>
  )
}
