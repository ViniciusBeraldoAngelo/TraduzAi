import { useI18n } from '../i18n/context'
import { errorText } from './errorText'

export function ErrorMessage({ error }: { error: unknown }) {
  const { t } = useI18n()
  if (!error) return null
  return (
    <p className="error" role="alert">
      {errorText(error, t('common.genericError'), t('common.offline'))}
    </p>
  )
}
