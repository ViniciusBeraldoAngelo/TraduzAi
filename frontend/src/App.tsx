import { BrowserRouter, Route, Routes } from 'react-router'

import { ComingSoon } from './components/ComingSoon'
import { Layout } from './components/Layout'
import { ArticlePage } from './pages/ArticlePage'
import { FeedPage } from './pages/FeedPage'
import { NewArticlePage } from './pages/NewArticlePage'
import { PracticePage } from './pages/PracticePage'
import { PracticePrototype } from './practice/PracticePrototype'
import { SettingsPage } from './pages/SettingsPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<FeedPage />} />
          <Route path="artigos/novo" element={<NewArticlePage />} />
          <Route path="artigos/:id" element={<ArticlePage />} />
          <Route path="artigos/:id/praticar" element={<PracticePage />} />
          <Route
            path="historico"
            element={
              <ComingSoon
                title="Histórico"
                description="Todas as suas traduções, com nota, erros e versão sugerida."
                phase="Fase 3: prática com IA"
              />
            }
          />
          <Route
            path="vocabulario"
            element={
              <ComingSoon
                title="Vocabulário"
                description="Palavras e expressões que você salvou durante a prática."
                phase="Fase 4: vocabulário e estatísticas"
              />
            }
          />
          <Route
            path="estatisticas"
            element={
              <ComingSoon
                title="Estatísticas"
                description="Ranking dos tipos de erro que você mais comete."
                phase="Fase 4: vocabulário e estatísticas"
              />
            }
          />
          <Route path="configuracoes" element={<SettingsPage />} />
          <Route path="prototipo/pratica" element={<PracticePrototype />} />
          <Route
            path="*"
            element={<ComingSoon title="Página não encontrada" description="Esse endereço não existe." phase="404" />}
          />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
