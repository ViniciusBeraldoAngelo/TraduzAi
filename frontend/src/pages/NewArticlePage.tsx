import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'

import { createManualArticle } from '../api/articles'
import { listTopics } from '../api/topics'
import type { Topic } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'

export function NewArticlePage() {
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
      setError(new Error('Preencha título, tema e texto.'))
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
        ← Voltar ao feed
      </Link>
      <h1>Colar artigo</h1>
      <form className="card form-stack" onSubmit={submit} noValidate>
        <label>
          Título
          <input value={title} onChange={(e) => setTitle(e.target.value)} />
        </label>
        <div className="form-row">
          <label>
            Tema
            <select value={topicId} onChange={(e) => setTopicId(e.target.value)}>
              <option value="">Escolha...</option>
              {topics.map((topic) => (
                <option key={topic.id} value={topic.id}>
                  {topic.name}
                </option>
              ))}
            </select>
          </label>
          <label>
            Autor (opcional)
            <input value={author} onChange={(e) => setAuthor(e.target.value)} />
          </label>
        </div>
        <label>
          Link do original (opcional)
          <input type="url" value={url} onChange={(e) => setUrl(e.target.value)} placeholder="https://..." />
        </label>
        <label>
          Texto em inglês
          <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={14}
            placeholder="Cole o texto aqui. Deixe uma linha em branco entre os parágrafos."
          />
        </label>
        <div className="actions">
          <button type="submit" className="primary" disabled={saving}>
            {saving ? 'Salvando...' : 'Salvar artigo'}
          </button>
        </div>
        <ErrorMessage error={error} />
      </form>
    </section>
  )
}
