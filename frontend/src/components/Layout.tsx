import { NavLink, Outlet } from 'react-router'

import { useI18n } from '../i18n/context'
import type { MessageKey } from '../i18n/messages'
import { Preferences } from './Preferences'

const links: { to: string; label: MessageKey; end?: boolean }[] = [
  { to: '/', label: 'nav.feed', end: true },
  { to: '/historico', label: 'nav.history' },
  { to: '/vocabulario', label: 'nav.vocabulary' },
  { to: '/estatisticas', label: 'nav.stats' },
  { to: '/configuracoes', label: 'nav.settings' },
]

export function Layout() {
  const { t } = useI18n()
  return (
    <div className="app">
      <header className="topbar">
        <NavLink to="/" className="brand">
          Traduz<span>Ai</span>
        </NavLink>
        <nav className="nav">
          {links.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              end={link.end}
              className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}
            >
              {t(link.label)}
            </NavLink>
          ))}
        </nav>
        <Preferences />
      </header>
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
