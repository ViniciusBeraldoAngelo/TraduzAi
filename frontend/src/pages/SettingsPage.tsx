import { SourcesSection } from './SourcesSection'
import { TopicsSection } from './TopicsSection'

export function SettingsPage() {
  return (
    <section>
      <h1>Configurações</h1>
      <TopicsSection />
      <SourcesSection />
    </section>
  )
}
