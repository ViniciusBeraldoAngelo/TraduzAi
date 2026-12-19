import { useEffect, useState } from 'react'

import { listTopics, updateTopicSelection } from '../api/topics'
import type { Topic } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'

export function TopicsSection() {
  const { t } = useI18n()
  const [topics, setTopics] = useState<Topic[]>([])
  const [selected, setSelected] = useState<Set<number>>(new Set())
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [saved, setSaved] = useState(false)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    listTopics()
      .then((data) => {
        setTopics(data)
        setSelected(new Set(data.filter((t) => t.selected).map((t) => t.id)))
      })
      .catch(setError)
      .finally(() => setLoading(false))
  }, [])

  const toggle = (id: number) => {
    setSaved(false)
    setSelected((current) => {
      const next = new Set(current)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  const save = async () => {
    setSaving(true)
    setError(null)
    try {
      const updated = await updateTopicSelection([...selected])
      setTopics(updated)
      setSaved(true)
    } catch (e) {
      setError(e)
    } finally {
      setSaving(false)
    }
  }

  const unchanged = topics.every((t) => t.selected === selected.has(t.id))

  return (
    <section className="card">
      <h2>{t('topics.title')}</h2>
      <p className="hint">{t('topics.hint')}</p>

      {loading ? (
        <p className="hint">{t('topics.loading')}</p>
      ) : (
        <div className="chips">
          {topics.map((topic) => (
            <button
              key={topic.id}
              type="button"
              className={selected.has(topic.id) ? 'chip on' : 'chip'}
              aria-pressed={selected.has(topic.id)}
              onClick={() => toggle(topic.id)}
            >
              {topic.name}
            </button>
          ))}
        </div>
      )}

      <div className="actions">
        <button type="button" className="primary" onClick={save} disabled={saving || loading || unchanged}>
          {saving ? t('common.saving') : t('topics.save')}
        </button>
        {saved && unchanged && <span className="success">{t('topics.saved')}</span>}
      </div>
      <ErrorMessage error={error} />
    </section>
  )
}
