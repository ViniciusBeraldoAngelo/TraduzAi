import { useCallback, useMemo, useState } from 'react'
import type { ReactNode } from 'react'

import { I18nContext } from './context'
import { format, messages } from './messages'
import type { Lang, MessageKey } from './messages'
import { formatDateFor } from './dates'
import type { DateStyle } from './dates'

const STORAGE_KEY = 'traduzai.lang'

function initialLang(): Lang {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    if (saved === 'pt' || saved === 'en') return saved
  } catch {
    // armazenamento indisponível: usa o padrão
  }
  return 'pt'
}

export function I18nProvider({ children }: { children: ReactNode }) {
  const [lang, setLangState] = useState<Lang>(initialLang)

  const setLang = useCallback((next: Lang) => {
    setLangState(next)
    document.documentElement.lang = next === 'pt' ? 'pt-BR' : 'en'
    try {
      localStorage.setItem(STORAGE_KEY, next)
    } catch {
      // ignora: a escolha vale só nesta sessão
    }
  }, [])

  const value = useMemo(() => {
    const locale = lang === 'pt' ? 'pt-BR' : 'en-US'
    return {
      lang,
      setLang,
      t: (key: MessageKey, params?: Record<string, string | number>) => format(messages[lang][key], params),
      number: (value: number, fractionDigits = 1) =>
        value.toLocaleString(locale, { minimumFractionDigits: fractionDigits, maximumFractionDigits: fractionDigits }),
      date: (value: string | null, style: DateStyle = 'medium') => formatDateFor(locale, value, style),
    }
  }, [lang, setLang])

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>
}
