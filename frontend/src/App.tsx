import { BrowserRouter, Route, Routes } from 'react-router'

import { Layout } from './components/Layout'
import { NotFound } from './components/NotFound'
import { ArticlePage } from './pages/ArticlePage'
import { FeedPage } from './pages/FeedPage'
import { HistoryPage } from './pages/HistoryPage'
import { NewArticlePage } from './pages/NewArticlePage'
import { PracticePage } from './pages/PracticePage'
import { PracticePrototype } from './practice/PracticePrototype'
import { SettingsPage } from './pages/SettingsPage'
import { StatsPage } from './pages/StatsPage'
import { VocabularyPage } from './pages/VocabularyPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<FeedPage />} />
          <Route path="artigos/novo" element={<NewArticlePage />} />
          <Route path="artigos/:id" element={<ArticlePage />} />
          <Route path="artigos/:id/praticar" element={<PracticePage />} />
          <Route path="historico" element={<HistoryPage />} />
          <Route path="vocabulario" element={<VocabularyPage />} />
          <Route path="estatisticas" element={<StatsPage />} />
          <Route path="configuracoes" element={<SettingsPage />} />
          <Route path="prototipo/pratica" element={<PracticePrototype />} />
          <Route
            path="*"
            element={<NotFound />}
          />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
