import type { Direction, ErrorType, PracticeParagraph, RowState } from './types'

/** Artigo de exemplo do protótipo (texto escrito para o teste, não vem de nenhuma fonte). */
export const mockArticle = {
  title: 'How community radio keeps rural Peru connected',
  source: 'Global Voices',
  author: 'Ana Torres',
  paragraphs: [
    {
      id: 1,
      en: 'Community radio stations have become a lifeline for rural families in the Andes, sharing weather alerts and market prices in Quechua.',
      pt: 'As rádios comunitárias se tornaram um apoio vital para as famílias rurais nos Andes, compartilhando alertas meteorológicos e preços de mercado em quéchua.',
      glossaryEn: [
        { term: 'have become', translation: 'se tornaram' },
        { term: 'lifeline', translation: 'apoio vital, salva-vidas' },
        { term: 'rural families', translation: 'famílias rurais' },
        { term: 'sharing', translation: 'compartilhando, transmitindo' },
        { term: 'weather alerts', translation: 'alertas meteorológicos' },
        { term: 'market prices', translation: 'preços de mercado' },
      ],
      glossaryPt: [
        { term: 'se tornaram', translation: 'have become' },
        { term: 'apoio vital', translation: 'lifeline' },
        { term: 'famílias rurais', translation: 'rural families' },
        { term: 'compartilhando', translation: 'sharing' },
        { term: 'alertas meteorológicos', translation: 'weather alerts' },
        { term: 'preços de mercado', translation: 'market prices' },
      ],
    },
    {
      id: 2,
      en: 'Most stations run on solar panels and volunteer work, and many hosts learned to use the equipment only a few months ago.',
      pt: 'A maioria das estações funciona com painéis solares e trabalho voluntário, e muitos apresentadores aprenderam a usar os equipamentos há apenas alguns meses.',
      glossaryEn: [
        { term: 'run on', translation: 'funcionam com' },
        { term: 'solar panels', translation: 'painéis solares' },
        { term: 'volunteer work', translation: 'trabalho voluntário' },
        { term: 'hosts', translation: 'apresentadores' },
        { term: 'equipment', translation: 'equipamentos (incontável em inglês)' },
        { term: 'a few months ago', translation: 'há alguns meses' },
      ],
      glossaryPt: [
        { term: 'funciona com', translation: 'runs on' },
        { term: 'painéis solares', translation: 'solar panels' },
        { term: 'trabalho voluntário', translation: 'volunteer work' },
        { term: 'apresentadores', translation: 'hosts, presenters' },
        { term: 'há apenas alguns meses', translation: 'only a few months ago' },
      ],
    },
    {
      id: 3,
      en: 'Listeners call in to ask for songs, report missing animals and even settle small disputes between neighbors on air.',
      pt: 'Os ouvintes ligam para pedir músicas, avisar sobre animais perdidos e até resolver pequenas brigas entre vizinhos ao vivo.',
      glossaryEn: [
        { term: 'Listeners', translation: 'ouvintes' },
        { term: 'call in', translation: 'ligam (para o programa)' },
        { term: 'missing', translation: 'perdidos, desaparecidos' },
        { term: 'settle', translation: 'resolver' },
        { term: 'disputes', translation: 'brigas, desentendimentos' },
        { term: 'on air', translation: 'ao vivo, no ar' },
      ],
      glossaryPt: [
        { term: 'ouvintes', translation: 'listeners' },
        { term: 'ligam', translation: 'call in' },
        { term: 'perdidos', translation: 'missing, lost' },
        { term: 'resolver', translation: 'settle, solve' },
        { term: 'brigas', translation: 'disputes, fights' },
        { term: 'ao vivo', translation: 'on air, live' },
      ],
    },
    {
      id: 4,
      en: 'Researchers say the stations could become a model for other regions where the internet is still slow or too expensive.',
      pt: 'Pesquisadores dizem que as estações podem se tornar um modelo para outras regiões onde a internet ainda é lenta ou cara demais.',
      glossaryEn: [
        { term: 'Researchers', translation: 'pesquisadores' },
        { term: 'could become', translation: 'poderiam se tornar' },
        { term: 'still', translation: 'ainda' },
        { term: 'too expensive', translation: 'cara demais' },
      ],
      glossaryPt: [
        { term: 'Pesquisadores', translation: 'researchers' },
        { term: 'podem se tornar', translation: 'could become' },
        { term: 'ainda', translation: 'still' },
        { term: 'cara demais', translation: 'too expensive' },
      ],
    },
  ] satisfies PracticeParagraph[],
}

interface CannedError {
  type: ErrorType
  excerpt: string
  correction: string
  explanation: string
}

/** Erros que a "IA" simulada reconhece, por parágrafo e sentido. */
export const cannedErrors: Record<Direction, Record<number, CannedError[]>> = {
  EN_PT: {
    1: [
      {
        type: 'FALSE_COGNATE',
        excerpt: 'linha de vida',
        correction: 'apoio vital',
        explanation: '"Lifeline" aqui é figurado: algo essencial para manter as pessoas seguras e conectadas. "Linha de vida" em português é um equipamento de segurança.',
      },
      {
        type: 'AGREEMENT',
        excerpt: 'tem se tornado',
        correction: 'têm se tornado / se tornaram',
        explanation: 'O sujeito "as rádios" está no plural, então o verbo ter leva acento: "têm". "Se tornaram" também traduz bem "have become".',
      },
      {
        type: 'VOCABULARY',
        excerpt: 'dividindo',
        correction: 'compartilhando',
        explanation: '"Sharing" no sentido de transmitir informação é "compartilhar". "Dividir" passa a ideia de repartir algo em partes.',
      },
    ],
    2: [
      {
        type: 'VOCABULARY',
        excerpt: 'hosts',
        correction: 'apresentadores',
        explanation: '"Hosts" de rádio são os apresentadores. Evite manter a palavra em inglês quando há uma equivalente comum em português.',
      },
      {
        type: 'VERB_TENSE',
        excerpt: 'faz poucos meses atrás',
        correction: 'há poucos meses',
        explanation: '"Há" já indica tempo decorrido; "atrás" junto com "faz" ou "há" fica redundante.',
      },
    ],
    3: [
      {
        type: 'VOCABULARY',
        excerpt: 'assentar',
        correction: 'resolver',
        explanation: '"Settle a dispute" é resolver ou encerrar uma briga. "Assentar" não tem esse sentido.',
      },
      {
        type: 'FALSE_COGNATE',
        excerpt: 'no ar',
        correction: 'ao vivo',
        explanation: '"No ar" não está errado, mas "ao vivo" é mais natural quando se fala do que acontece durante o programa.',
      },
    ],
    4: [
      {
        type: 'VERB_TENSE',
        excerpt: 'poderão',
        correction: 'podem / poderiam',
        explanation: '"Could" expressa possibilidade, não futuro certo: "podem" ou "poderiam" ficam mais fiéis.',
      },
    ],
  },
  PT_EN: {
    1: [
      {
        type: 'VOCABULARY',
        excerpt: 'vital support',
        correction: 'lifeline',
        explanation: '"Vital support" é compreensível, mas "lifeline" é a expressão natural para algo essencial que mantém as pessoas conectadas.',
      },
      {
        type: 'AGREEMENT',
        excerpt: 'informations',
        correction: 'information',
        explanation: '"Information" é incontável em inglês: não vai para o plural.',
      },
    ],
    2: [
      {
        type: 'PREPOSITION',
        excerpt: 'since a few months',
        correction: 'a few months ago',
        explanation: 'Para dizer "há X tempo" no sentido de tempo passado, o inglês usa "ago" depois do período: "a few months ago".',
      },
      {
        type: 'AGREEMENT',
        excerpt: 'equipments',
        correction: 'equipment',
        explanation: '"Equipment" é incontável em inglês: não vai para o plural.',
      },
    ],
    3: [
      {
        type: 'FALSE_COGNATE',
        excerpt: 'discussions',
        correction: 'disputes / arguments',
        explanation: '"Discussion" em inglês é uma conversa ou debate, sem a ideia de briga. Para briga, use "dispute" ou "argument".',
      },
    ],
    4: [
      {
        type: 'WORD_ORDER',
        excerpt: 'expensive too much',
        correction: 'too expensive',
        explanation: 'Em inglês, "too" vem antes do adjetivo: "too expensive".',
      },
    ],
  },
}

/** Estado inicial do protótipo: um parágrafo já corrigido e um rascunho em andamento. */
export function initialRows(direction: Direction): Record<number, RowState> {
  const empty = (): RowState => ({ draft: '', status: 'editing', attempts: [] })
  const rows: Record<number, RowState> = { 1: empty(), 2: empty(), 3: empty(), 4: empty() }
  if (direction === 'EN_PT') {
    const firstTry =
      'As rádios comunitárias tem se tornado uma linha de vida para famílias rurais nos Andes, dividindo alertas do tempo e preços de mercado em quéchua.'
    rows[1] = {
      draft: firstTry,
      status: 'corrected',
      attempts: [
        {
          text: firstTry,
          correction: {
            score: 6.5,
            errors: cannedErrors.EN_PT[1].map((e) => ({ ...e })),
            suggested: mockArticle.paragraphs[0].pt,
            vocabulary: [
              { term: 'lifeline', translation: 'apoio vital, salva-vidas' },
              { term: 'weather alerts', translation: 'alertas meteorológicos' },
            ],
          },
        },
      ],
    }
    rows[2] = {
      draft: 'A maioria das estações funciona com painéis solares e trabalho voluntário, e muitos hosts aprenderam',
      status: 'editing',
      attempts: [],
    }
  }
  return rows
}
