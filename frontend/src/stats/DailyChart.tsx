import { useState } from 'react'

import type { DayStat } from '../api/stats'
import { useI18n } from '../i18n/context'
import { useWidth } from './useWidth'

const HEIGHT = 200
const PAD = { top: 16, right: 12, bottom: 26, left: 32 }

interface DailyChartProps {
  kind: 'score' | 'paragraphs'
  days: DayStat[]
  /** Linha de referência (a meta diária no gráfico de parágrafos). */
  goal?: number
  label: string
}

/**
 * Gráfico diário de uma série só: linha para a nota média (0 a 10, com falhas
 * nos dias sem prática) e barras para os parágrafos. Passar o mouse ou tocar
 * num dia mostra os valores.
 */
export function DailyChart({ kind, days, goal, label }: DailyChartProps) {
  const { t, number, date } = useI18n()
  const [ref, width] = useWidth<HTMLDivElement>()
  const [hover, setHover] = useState<number | null>(null)

  const plotW = Math.max(120, width - PAD.left - PAD.right)
  const plotH = HEIGHT - PAD.top - PAD.bottom
  const step = plotW / days.length

  const maxParagraphs = Math.max(goal ?? 0, ...days.map((d) => d.paragraphs), 1)
  const yMax = kind === 'score' ? 10 : niceMax(maxParagraphs)
  const ticks = kind === 'score' ? [0, 5, 10] : [0, yMax / 2, yMax].filter((v) => Number.isInteger(v))
  const y = (value: number) => PAD.top + plotH - (value / yMax) * plotH
  const xCenter = (index: number) => PAD.left + step * index + step / 2

  const value = (d: DayStat) => (kind === 'score' ? d.averageScore : d.paragraphs)

  // Linha da nota: um segmento por trecho contínuo de dias com prática.
  const segments: string[] = []
  if (kind === 'score') {
    let current: string[] = []
    days.forEach((d, i) => {
      if (d.averageScore === null) {
        if (current.length) segments.push(current.join(' '))
        current = []
      } else {
        current.push(`${current.length ? 'L' : 'M'}${xCenter(i).toFixed(1)},${y(d.averageScore).toFixed(1)}`)
      }
    })
    if (current.length) segments.push(current.join(' '))
  }

  const labelEvery = Math.max(1, Math.ceil(days.length / Math.max(2, Math.floor(plotW / 64))))
  const barW = Math.max(2, Math.min(28, step - 2))
  const showMarkers = step >= 10
  const hovered = hover === null ? null : days[hover]

  return (
    <div className="chart" ref={ref}>
      <svg
        width={width}
        height={HEIGHT}
        role="img"
        aria-label={label}
        onMouseLeave={() => setHover(null)}
      >
        {ticks.map((tick) => (
          <g key={tick}>
            <line className="chart-grid" x1={PAD.left} x2={PAD.left + plotW} y1={y(tick)} y2={y(tick)} />
            <text className="chart-axis" x={PAD.left - 8} y={y(tick)} dy="0.32em" textAnchor="end">
              {tick}
            </text>
          </g>
        ))}

        {days.map((d, i) =>
          i % labelEvery === (days.length - 1) % labelEvery ? (
            <text key={d.date} className="chart-axis" x={xCenter(i)} y={HEIGHT - 6} textAnchor="middle">
              {date(d.date, 'short')}
            </text>
          ) : null,
        )}

        {hover !== null && (
          <line className="chart-crosshair" x1={xCenter(hover)} x2={xCenter(hover)} y1={PAD.top} y2={PAD.top + plotH} />
        )}

        {kind === 'paragraphs' &&
          days.map((d, i) =>
            d.paragraphs > 0 ? (
              <path
                key={d.date}
                className={hover === null || hover === i ? 'chart-bar' : 'chart-bar dim'}
                d={roundedBar(xCenter(i) - barW / 2, y(d.paragraphs), barW, y(0) - y(d.paragraphs))}
              />
            ) : null,
          )}

        {kind === 'paragraphs' && goal !== undefined && (
          <g>
            <line className="chart-goal" x1={PAD.left} x2={PAD.left + plotW} y1={y(goal)} y2={y(goal)} />
            <text className="chart-goal-label" x={PAD.left + plotW} y={y(goal) - 5} textAnchor="end">
              {t('stats.chart.goalLine', { n: goal })}
            </text>
          </g>
        )}

        {kind === 'score' &&
          segments.map((segment, i) => <path key={i} className="chart-line" d={segment} />)}
        {kind === 'score' &&
          days.map((d, i) =>
            d.averageScore !== null && (showMarkers || hover === i || isolated(days, i)) ? (
              <circle
                key={d.date}
                className="chart-dot"
                cx={xCenter(i)}
                cy={y(d.averageScore)}
                r={hover === i ? 5 : 4}
              />
            ) : null,
          )}

        {/* Áreas de toque maiores que as marcas: a coluna inteira de cada dia. */}
        {days.map((d, i) => (
          <rect
            key={d.date}
            x={PAD.left + step * i}
            y={PAD.top}
            width={step}
            height={plotH}
            fill="transparent"
            onMouseEnter={() => setHover(i)}
            onTouchStart={() => setHover(i)}
          />
        ))}
      </svg>

      {hovered && hover !== null && (
        <div
          className="chart-tooltip"
          // Fica no canto oposto ao dia apontado, para não cobrir os pontos vizinhos.
          style={
            xCenter(hover) > width / 2
              ? { left: PAD.left + 8, top: PAD.top }
              : { right: PAD.right + 8, top: PAD.top }
          }
        >
          <strong>{date(hovered.date, 'day')}</strong>
          {kind === 'score' ? (
            <span>
              {hovered.averageScore === null
                ? t('stats.chart.noScore')
                : `${t('stats.average')}: ${number(hovered.averageScore)}`}
            </span>
          ) : (
            <span>
              {t('stats.col.paragraphs')}: {value(hovered)}
              {goal !== undefined && ` / ${goal}`}
            </span>
          )}
          {hovered.attempts > 0 && <span className="hint">{t('stats.attempts', { n: hovered.attempts })}</span>}
        </div>
      )}
    </div>
  )
}

function niceMax(value: number): number {
  if (value <= 4) return 4
  if (value <= 10) return value % 2 === 0 ? value : value + 1
  return Math.ceil(value / 5) * 5
}

/** Dia com nota cercado de dias sem prática: sem o ponto, ele sumiria da linha. */
function isolated(days: DayStat[], i: number): boolean {
  return (i === 0 || days[i - 1].averageScore === null) && (i === days.length - 1 || days[i + 1].averageScore === null)
}

/** Barra com o topo arredondado (4px) e a base reta, apoiada no eixo. */
function roundedBar(x: number, top: number, w: number, h: number): string {
  const r = Math.min(4, w / 2, h)
  const bottom = top + h
  return `M${x},${bottom} V${top + r} Q${x},${top} ${x + r},${top} H${x + w - r} Q${x + w},${top} ${x + w},${top + r} V${bottom} Z`
}
