import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useParams } from 'react-router'

import { getArticle, replaceArticleContent } from '../api/articles'
import type { ArticleDetail } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { formatDate } from '../utils/format'

export function ArticlePage() {
  const { id } = useParams()
  const [article, setArticle] = useState<ArticleDetail | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [text, setText] = useState('')
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<unknown>(null)

  useEffect(() => {
    getArticle(Number(id)).then(setArticle).catch(setError)
  }, [id])

  const saveContent = async (event: FormEvent) => {
    event.preventDefault()
    if (!article) return
    if (!text.trim()) {
      setFormError(new Error('Cole o texto do artigo antes de salvar.'))
      return
    }
    setSaving(true)
    setFormError(null)
    try {
      setArticle(await replaceArticleContent(article.id, text))
      setText('')
    } catch (e) {
      setFormError(e)
    } finally {
      setSaving(false)
    }
  }

  if (error) {
    return (
      <section>
        <Link to="/" className="back">
          ← Voltar ao feed
        </Link>
        <ErrorMessage error={error} />
      </section>
    )
  }
  if (!article) {
    return <p className="hint">Carregando...</p>
  }

  return (
    <section>
      <Link to="/" className="back">
        ← Voltar ao feed
      </Link>

      <article className="card">
        <div className="article-meta">
          <span>{article.sourceName}</span>
          <span>{article.topicName}</span>
          {article.publishedAt && <span>{formatDate(article.publishedAt)}</span>}
        </div>
        <h1 className="article-title">{article.title}</h1>
        {(article.author || article.externalUrl) && (
          <p className="attribution">
            {article.author && <>Por {article.author}. </>}
            {article.externalUrl && (
              <>
                Publicado originalmente em{' '}
                <a href={article.externalUrl} target="_blank" rel="noreferrer">
                  {article.sourceName}
                </a>
                .
              </>
            )}
          </p>
        )}

        {article.contentLevel === 'FULL' ? (
          <>
            <div className="actions start-practice">
              <Link to={`/artigos/${article.id}/praticar`} className="button primary">
                Praticar este artigo
              </Link>
              <span className="hint">{article.paragraphs.length} parágrafos</span>
            </div>
            <ol className="paragraphs">
              {article.paragraphs.map((paragraph) => (
                <li key={paragraph.id}>{paragraph.text}</li>
              ))}
            </ol>
          </>
        ) : (
          <>
            {article.summary && <p className="article-summary">{article.summary}</p>}
            <div className="paste-box">
              <h2>Esta fonte só entrega o resumo</h2>
              <p className="hint">
                Abra o{' '}
                {article.externalUrl ? (
                  <a href={article.externalUrl} target="_blank" rel="noreferrer">
                    artigo original
                  </a>
                ) : (
                  'artigo original'
                )}
                , copie o texto e cole abaixo. Deixe uma linha em branco entre os parágrafos.
              </p>
              <form onSubmit={saveContent} noValidate>
                <textarea
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  rows={10}
                  placeholder="Cole aqui o texto completo do artigo"
                />
                <div className="actions">
                  <button type="submit" className="primary" disabled={saving}>
                    {saving ? 'Salvando...' : 'Salvar texto completo'}
                  </button>
                </div>
              </form>
              <ErrorMessage error={formError} />
            </div>
          </>
        )}
      </article>
    </section>
  )
}
