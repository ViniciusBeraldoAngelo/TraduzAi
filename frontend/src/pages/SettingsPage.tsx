import { useI18n } from '../i18n/context'
import { GoalSection } from './GoalSection'
import { SourcesSection } from './SourcesSection'
import { TopicsSection } from './TopicsSection'

export function SettingsPage() {
  const { t } = useI18n()
  return (
    <section>
      <h1>{t('settings.title')}</h1>
      <GoalSection />
      <TopicsSection />
      <SourcesSection />
    </section>
  )
}
