import { NavLink, Outlet } from 'react-router'

const links = [
  { to: '/', label: 'Feed', end: true },
  { to: '/historico', label: 'Histórico' },
  { to: '/vocabulario', label: 'Vocabulário' },
  { to: '/estatisticas', label: 'Estatísticas' },
  { to: '/configuracoes', label: 'Configurações' },
]

export function Layout() {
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
              {link.label}
            </NavLink>
          ))}
        </nav>
      </header>
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
