import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useParams } from 'react-router'

import { getArticle, replaceArticleContent } from '../api/articles'
import type { ArticleDetail } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'

export function ArticlePage() {
  const { t, date } = useI18n()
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
      setFormError(new Error(t('article.pasteFirst')))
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
          {t('common.backToFeed')}
        </Link>
        <ErrorMessage error={error} />
      </section>
    )
  }
  if (!article) {
    return <p className="hint">{t('common.loading')}</p>
  }

  return (
    <section>
      <Link to="/" className="back">
        {t('common.backToFeed')}
      </Link>

      <article className="card">
        <div className="article-meta">
          <span>{article.sourceName}</span>
          <span>{article.topicName}</span>
          {article.publishedAt && <span>{date(article.publishedAt)}</span>}
        </div>
        <h1 className="article-title">{article.title}</h1>
        {(article.author || article.externalUrl) && (
          <p className="attribution">
            {article.author && <>{t('common.by', { name: article.author })}. </>}
            {article.externalUrl && (
              <>
                {t('article.originally')}{' '}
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
                {t('practice.start')}
              </Link>
              <span className="hint">{t('article.paragraphs', { n: article.paragraphs.length })}</span>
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
              <h2>{t('article.summaryOnly')}</h2>
              <p className="hint">
                {t('article.pasteHintBefore')}{' '}
                {article.externalUrl ? (
                  <a href={article.externalUrl} target="_blank" rel="noreferrer">
                    {t('article.originalLink')}
                  </a>
                ) : (
                  t('article.originalLink')
                )}
                {t('article.pasteHintAfter')}
              </p>
              <form onSubmit={saveContent} noValidate>
                <textarea
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  rows={10}
                  placeholder={t('article.pastePlaceholder')}
                />
                <div className="actions">
                  <button type="submit" className="primary" disabled={saving}>
                    {saving ? t('common.saving') : t('article.saveFull')}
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
