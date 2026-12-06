import type { Chave, Metodo, Movimento, Reserva, Sala, TipoMovimento } from '../types'

/**
 * Chamadas ao back-end (Spring Boot, pasta backend/ do repositório).
 * Em desenvolvimento o Vite repassa /api para http://localhost:8080; em outro endereço, defina VITE_API_URL.
 */
const BASE = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')

export class ApiError extends Error {
  constructor(
    readonly status: number,
    /** Código da regra recusada (sem_reserva_ativa, nao_titular, regra_chave_reserva...). */
    readonly codigo: string | undefined,
    message: string,
  ) {
    super(message)
  }
}

async function req<T>(method: 'GET' | 'POST' | 'PUT', path: string, body?: unknown): Promise<T> {
  let res: Response
  try {
    res = await fetch(BASE + path, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'sem_conexao', 'Sem conexão com o servidor do Checkeys.')
  }
  if (!res.ok) {
    let p: { detail?: string; codigo?: string } = {}
    try {
      p = await res.json()
    } catch {
      /* corpo vazio ou não JSON */
    }
    throw new ApiError(res.status, p.codigo, p.detail ?? `O servidor respondeu com erro ${res.status}.`)
  }
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

export interface Snapshot {
  salas: Sala[]
  chaves: Chave[]
  reservas: Reserva[]
  movimentos: Movimento[]
}

export interface RetiradaBody {
  chaveId: string
  reservaId: string
  matricula: string
  metodo: Metodo
  operador: string
}

export type OcorrenciaBody = Partial<Omit<Movimento, 'id' | 'ts' | 'tipo'>> & { tipo: TipoMovimento; metodo: Metodo; operador: string }

export type NovaReservaBody = Pick<Reserva, 'salaId' | 'titular' | 'matricula' | 'email' | 'inicio' | 'fim'>

export const api = {
  estado: () => req<Snapshot>('GET', '/api/estado'),
  retirada: (b: RetiradaBody) => req<{ chave: Chave; movimento: Movimento }>('POST', '/api/movimentacoes/retirada', b),
  devolucao: (b: { chaveId: string; metodo: Metodo; operador: string }) =>
    req<{ atrasoMin: number; chave: Chave; movimento: Movimento }>('POST', '/api/movimentacoes/devolucao', b),
  ocorrencia: (b: OcorrenciaBody) => req<Movimento>('POST', '/api/movimentacoes/ocorrencia', b),
  novaReserva: (b: NovaReservaBody) => req<Reserva>('POST', '/api/reservas', b),
  cancelarReserva: (id: string) => req<Reserva>('POST', `/api/reservas/${encodeURIComponent(id)}/cancelar`),
  gerarExemplos: () => req<Reserva[]>('POST', '/api/reservas/exemplos'),
  renomearSala: (salaId: string, nome: string) => req<Sala>('PUT', `/api/salas/${encodeURIComponent(salaId)}`, { nome }),
  novoCodigo: (chaveId: string) => req<Chave>('PUT', `/api/chaves/${encodeURIComponent(chaveId)}/codigo`),
  vincularNfc: (chaveId: string, serial: string | null) => req<Chave>('PUT', `/api/chaves/${encodeURIComponent(chaveId)}/nfc`, { serial }),
  restaurar: () => req<Snapshot>('POST', '/api/demo/restaurar'),
}
