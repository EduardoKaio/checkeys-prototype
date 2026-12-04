import type { Chave, Estado, EstadoChave, Metodo, Reserva, TipoChave, TipoMovimento, Tom } from '../types'
import { dayKey } from '../lib/format'

export const salaNome = (s: Estado, salaId?: string) => s.salas.find((x) => x.id === salaId)?.nome ?? 'Sala'

export const chavesDaSala = (s: Estado, salaId: string) => s.chaves.filter((k) => k.salaId === salaId)

export const chaveDaSala = (s: Estado, salaId: string) =>
  s.chaves.find((k) => k.salaId === salaId && k.tipo === 'principal') ?? s.chaves.find((k) => k.salaId === salaId)

export const TIPO_CHAVE_LABEL: Record<TipoChave, string> = {
  principal: 'Principal',
  reserva: 'Reserva',
}

/** Simula o Módulo de Reservas: reserva confirmada para a sala neste momento. */
export const reservaAtiva = (s: Estado, salaId: string, t = Date.now()) =>
  s.reservas.find((r) => r.salaId === salaId && r.status === 'confirmada' && r.inicio <= t && t < r.fim)

export const proximaReserva = (s: Estado, salaId: string, t = Date.now()) =>
  s.reservas
    .filter((r) => r.salaId === salaId && r.status === 'confirmada' && r.inicio > t && dayKey(r.inicio) === dayKey(t))
    .sort((a, b) => a.inicio - b.inicio)[0]

export const estadoChave = (k: Chave, t = Date.now()): EstadoChave => {
  if (k.status === 'em_uso' && k.posse) return t > k.posse.fim ? 'late' : 'use'
  return 'ok'
}

export const estadoSala = (chaves: Chave[], t = Date.now()): EstadoChave => {
  if (chaves.some((k) => estadoChave(k, t) === 'late')) return 'late'
  if (chaves.some((k) => estadoChave(k, t) === 'use')) return 'use'
  return 'ok'
}

/**
 * RN06: Prioridade para a chave principal. A reserva só sai quando a principal
 * estiver indisponível (atrasada de reserva já encerrada) e houver nova reserva ativa.
 * Apenas 1 chave por reserva ativa.
 */
export function podeRetirarChave(
  s: Estado,
  k: Chave,
  reserva: Reserva,
  t = Date.now(),
): { ok: true } | { ok: false; motivo: string } {
  const daSala = chavesDaSala(s, k.salaId)
  const mesmaReserva = daSala.find((c) => c.status === 'em_uso' && c.posse?.reservaId === reserva.id)
  if (mesmaReserva) {
    return {
      ok: false,
      motivo: `A chave ${TIPO_CHAVE_LABEL[mesmaReserva.tipo].toLowerCase()} já foi retirada para esta reserva.`,
    }
  }
  if (k.tipo === 'reserva') {
    const principal = daSala.find((c) => c.tipo === 'principal')
    if (principal && principal.status === 'disponivel') {
      return {
        ok: false,
        motivo: 'A chave principal está disponível na bancada. Pela RN06, entregue a chave principal primeiro.',
      }
    }
    if (principal && estadoChave(principal, t) !== 'late') {
      return {
        ok: false,
        motivo: 'A chave principal está em uso dentro do horário. A reserva só pode sair se a principal estiver atrasada.',
      }
    }
    return { ok: true }
  }
  const reservaEmUso = daSala.find((c) => c.tipo === 'reserva' && c.status === 'em_uso' && estadoChave(c, t) !== 'late')
  if (reservaEmUso) {
    return {
      ok: false,
      motivo: 'A chave reserva desta sala já está em uso dentro do horário.',
    }
  }
  return { ok: true }
}

export const STATUS_LABEL: Record<EstadoChave, string> = { ok: 'Disponível', use: 'Em uso', late: 'Atrasada' }

export const METODO_LABEL: Record<Metodo, string> = {
  qr: 'QR Code',
  nfc: 'NFC',
  manual: 'Código digitado',
  simulado: 'Simulação',
  sem_leitura: 'Sem leitura',
}

export const TIPO_INFO: Record<TipoMovimento, { label: string; tom: Tom }> = {
  retirada: { label: 'Retirada', tom: 'use' },
  devolucao: { label: 'Devolução', tom: 'pri' },
  negada: { label: 'Negada', tom: 'late' },
  bloqueada: { label: 'Bloqueada', tom: 'warn' },
  desconhecida: { label: 'Não reconhecida', tom: 'muted' },
}

export function statusReserva(s: Estado, r: Reserva, now = Date.now()): { label: string; tom: Tom } {
  if (r.status === 'cancelada') return { label: 'Cancelada', tom: 'muted' }
  if (r.fim <= now) return { label: 'Encerrada', tom: 'muted' }
  if (r.inicio <= now) {
    const k = chavesDaSala(s, r.salaId).find((c) => c.status === 'em_uso' && c.posse?.reservaId === r.id)
    if (k) return { label: `Chave ${TIPO_CHAVE_LABEL[k.tipo].toLowerCase()} retirada`, tom: 'use' }
    return { label: 'Aguardando retirada', tom: 'info' }
  }
  return { label: 'Próxima', tom: 'ok' }
}
