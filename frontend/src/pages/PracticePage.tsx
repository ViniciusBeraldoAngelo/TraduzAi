import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router'

import { getArticle } from '../api/articles'
import type { ArticleDetail } from '../api/types'
import { ErrorMessage } from '../components/ErrorMessage'
import { useI18n } from '../i18n/context'
import { createApiAdapter } from '../practice/apiAdapter'
import { PracticeWorkspace } from '../practice/PracticeWorkspace'

export function PracticePage() {
  const { id } = useParams()
  const articleId = Number(id)
  const { t } = useI18n()
  const [article, setArticle] = useState<ArticleDetail | null>(null)
  const [error, setError] = useState<unknown>(null)
  const adapter = useMemo(() => createApiAdapter(articleId), [articleId])

  useEffect(() => {
    getArticle(articleId).then(setArticle).catch(setError)
  }, [articleId])

  return (
    <>
      <Link to={`/artigos/${articleId}`} className="back">
        {t('practice.backToArticle')}
      </Link>
      {error ? (
        <ErrorMessage error={error} />
      ) : !article ? (
        <p className="hint">{t('practice.loading')}</p>
      ) : article.contentLevel !== 'FULL' ? (
        <p className="notice">{t('practice.notReady')}</p>
      ) : (
        <PracticeWorkspace
          meta={{
            title: article.title,
            source: article.sourceName,
            author: article.author,
            externalUrl: article.externalUrl,
          }}
          adapter={adapter}
        />
      )}
    </>
  )
}
