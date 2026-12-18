interface ComingSoonProps {
  title: string
  description: string
  phase: string
}

/** Página reservada para uma funcionalidade das próximas fases do MVP. */
export function ComingSoon({ title, description, phase }: ComingSoonProps) {
  return (
    <section>
      <h1>{title}</h1>
      <div className="card muted">
        <p>{description}</p>
        <span className="badge">{phase}</span>
      </div>
    </section>
  )
}
