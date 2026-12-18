import { useI18n } from '../i18n/context'
import type { Lang } from '../i18n/messages'
import { useTheme } from '../theme/useTheme'

/** Controles de tema e idioma da interface, no cabeçalho. */
export function Preferences() {
  const { lang, setLang, t } = useI18n()
  const { theme, cycle } = useTheme()

  return (
    <div className="preferences">
      <button type="button" className="pill-button" onClick={cycle}>
        {t(`prefs.theme.${theme}`)}
      </button>
      <select
        className="pill-select"
        value={lang}
        onChange={(e) => setLang(e.target.value as Lang)}
        aria-label={t('prefs.language')}
      >
        <option value="pt">PT</option>
        <option value="en">EN</option>
      </select>
    </div>
  )
}
