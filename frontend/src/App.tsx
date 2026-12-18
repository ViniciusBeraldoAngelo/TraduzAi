import { BrowserRouter, Route, Routes } from 'react-router'

import { ComingSoon } from './components/ComingSoon'
import { Layout } from './components/Layout'
import { SettingsPage } from './pages/SettingsPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route
            index
            element={
              <ComingSoon
                title="Feed"
                description="Notícias dos seus temas, vindas do Global Voices, do The Conversation, do HLTV e de textos colados."
                phase="Fase 2: busca de notícias"
              />
            }
          />
          <Route
            path="artigos/:id"
            element={
              <ComingSoon
                title="Prática"
                description="Leitura do artigo, tradução EN→PT ou PT→EN, modo ajuda e correção pela IA."
                phase="Fase 3: prática com IA"
              />
            }
          />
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
          <Route
            path="*"
            element={<ComingSoon title="Página não encontrada" description="Esse endereço não existe." phase="404" />}
          />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
