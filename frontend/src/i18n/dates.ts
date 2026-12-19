export type DateStyle = 'medium' | 'withTime' | 'day' | 'short'

/**
 * Formata uma data da API. 'day' e 'short' são para datas sem hora (AAAA-MM-DD),
 * lidas no fuso local para não voltar um dia.
 */
export function formatDateFor(locale: string, value: string | null, style: DateStyle): string {
  if (!value) return ''
  const date = /^\d{4}-\d{2}-\d{2}$/.test(value) ? new Date(`${value}T12:00:00`) : new Date(value)
  switch (style) {
    case 'withTime':
      return date.toLocaleString(locale, { dateStyle: 'short', timeStyle: 'short' })
    case 'day':
      return date.toLocaleDateString(locale, { weekday: 'short', day: 'numeric', month: 'short' })
    case 'short':
      return date.toLocaleDateString(locale, { day: 'numeric', month: 'numeric' })
    default:
      return date.toLocaleDateString(locale, { dateStyle: 'medium' })
  }
}
