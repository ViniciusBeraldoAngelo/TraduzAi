import type { Direction } from '../api/practice'
import { useI18n } from '../i18n/context'

const OPTIONS: (Direction | undefined)[] = [undefined, 'EN_PT', 'PT_EN']

/** Chips para filtrar por sentido da tradução (ou os dois). */
export function DirectionFilter({
  value,
  onChange,
  label,
}: {
  value: Direction | undefined
  onChange: (value: Direction | undefined) => void
  label: string
}) {
  const { t } = useI18n()
  return (
    <div className="chips filter" role="group" aria-label={label}>
      {OPTIONS.map((option) => (
        <button
          key={option ?? 'all'}
          type="button"
          className={value === option ? 'chip on' : 'chip'}
          aria-pressed={value === option}
          onClick={() => onChange(option)}
        >
          {option ? t(`practice.direction.${option}`) : t('stats.allDirections')}
        </button>
      ))}
    </div>
  )
}
