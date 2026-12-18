import type { ApiProblem } from './types'

export class ApiError extends Error {
  readonly problem: ApiProblem

  constructor(problem: ApiProblem) {
    super(problem.detail ?? problem.title ?? `Erro ${problem.status}`)
    this.problem = problem
  }
}

/** Chamada à API do TraduzAi. Erros viram ApiError com a mensagem do back-end. */
export async function api<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api${path}`, {
      ...init,
      headers: { 'Content-Type': 'application/json', ...init?.headers },
    })
  } catch {
    throw new ApiError({ status: 0, detail: 'Não foi possível conectar à API. O back-end está rodando?' })
  }

  if (!response.ok) {
    let problem: ApiProblem = { status: response.status }
    try {
      problem = { ...problem, ...((await response.json()) as Partial<ApiProblem>) }
    } catch {
      // resposta sem corpo JSON: fica só o status
    }
    throw new ApiError(problem)
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}
