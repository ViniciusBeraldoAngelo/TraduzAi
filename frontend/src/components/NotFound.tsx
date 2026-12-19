import { Link } from 'react-router'

import { useI18n } from '../i18n/context'

export function NotFound() {
  const { t } = useI18n()
  return (
    <section>
      <h1>{t('common.notFound.title')}</h1>
      <div className="card muted">
        <p>{t('common.notFound.text')}</p>
        <Link to="/">{t('common.backToFeed')}</Link>
      </div>
    </section>
  )
}
