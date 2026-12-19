import { createContext, useContext } from 'react'

import type { DateStyle } from './dates'
import type { Lang, MessageKey } from './messages'

export interface I18nValue {
  lang: Lang
  setLang: (lang: Lang) => void
  t: (key: MessageKey, params?: Record<string, string | number>) => string
  /** Formata números no padrão do idioma (ex.: 7,5 em português). */
  number: (value: number, fractionDigits?: number) => string
  /** Formata datas no padrão do idioma. */
  date: (value: string | null, style?: DateStyle) => string
}

export const I18nContext = createContext<I18nValue | null>(null)

export function useI18n(): I18nValue {
  const value = useContext(I18nContext)
  if (!value) throw new Error('useI18n precisa estar dentro de <I18nProvider>')
  return value
}
