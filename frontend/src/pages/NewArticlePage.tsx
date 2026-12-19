import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'

import { createManualArticle } from '../api/articles'
import { listTopics } from '../api/topics'
import type { Topic } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'

export function NewArticlePage() {
  const { t } = useI18n()
  const navigate = useNavigate()
  const [topics, setTopics] = useState<Topic[]>([])
  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [url, setUrl] = useState('')
  const [topicId, setTopicId] = useState('')
  const [text, setText] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    listTopics().then(setTopics).catch(setError)
  }, [])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!title.trim() || !topicId || !text.trim()) {
      setError(new Error(t('newArticle.missing')))
      return
    }
    setSaving(true)
    setError(null)
    try {
      const created = await createManualArticle({
        title: title.trim(),
        author: author.trim() || undefined,
        url: url.trim() || undefined,
        topicId: Number(topicId),
        text,
      })
      navigate(`/artigos/${created.id}`)
    } catch (e) {
      setError(e)
      setSaving(false)
    }
  }

  return (
    <section>
      <Link to="/" className="back">
        {t('common.backToFeed')}
      </Link>
      <h1>{t('newArticle.title')}</h1>
      <form className="card form-stack" onSubmit={submit} noValidate>
        <label>
          {t('newArticle.fieldTitle')}
          <input value={title} onChange={(e) => setTitle(e.target.value)} />
        </label>
        <div className="form-row">
          <label>
            {t('newArticle.topic')}
            <select value={topicId} onChange={(e) => setTopicId(e.target.value)}>
              <option value="">{t('newArticle.choose')}</option>
              {topics.map((topic) => (
                <option key={topic.id} value={topic.id}>
                  {topic.name}
                </option>
              ))}
            </select>
          </label>
          <label>
            {t('newArticle.author')}
            <input value={author} onChange={(e) => setAuthor(e.target.value)} />
          </label>
        </div>
        <label>
          {t('newArticle.link')}
          <input type="url" value={url} onChange={(e) => setUrl(e.target.value)} placeholder="https://..." />
        </label>
        <label>
          {t('newArticle.text')}
          <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={14}
            placeholder={t('newArticle.textPlaceholder')}
          />
        </label>
        <div className="actions">
          <button type="submit" className="primary" disabled={saving}>
            {saving ? t('common.saving') : t('newArticle.save')}
          </button>
        </div>
        <ErrorMessage error={error} />
      </form>
    </section>
  )
}
