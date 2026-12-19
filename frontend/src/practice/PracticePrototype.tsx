import { useMemo } from 'react'

import { createMockAdapter, mockMeta } from './mockAdapter'
import { PracticeWorkspace } from './PracticeWorkspace'

/** Protótipo da tela de prática: a mesma tela real, com artigo e correção simulados. */
export function PracticePrototype() {
  const adapter = useMemo(() => createMockAdapter(), [])
  return <PracticeWorkspace meta={mockMeta} adapter={adapter} />
}
