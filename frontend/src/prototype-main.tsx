import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'

import './index.css'
import { Preferences } from './components/Preferences'
import { I18nProvider } from './i18n/I18nProvider'
import { PracticePrototype } from './practice/PracticePrototype'

/** Ponto de entrada do protótipo publicado sozinho (sem API e sem rotas). */
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <I18nProvider>
      <div className="app">
        <header className="topbar">
          <span className="brand">
            Traduz<span>Ai</span>
          </span>
          <Preferences />
        </header>
        <main className="content">
          <PracticePrototype />
        </main>
      </div>
    </I18nProvider>
  </StrictMode>,
)
