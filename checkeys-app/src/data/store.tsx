import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { Box, Button, CircularProgress, Stack, Typography } from '@mui/material'
import type { Chave, Estado, Metodo, ModoLeitura, Movimento, Reserva, TipoMovimento } from '../types'
import { api, ApiError, type NovaReservaBody, type Snapshot } from './api'
import { useToast } from '../components/Toast'

/**
 * Estado do app. Salas, chaves, reservas e histórico vêm do back-end (Spring Boot + PostgreSQL), e as regras
 * (reserva ativa, titular, RN06, atraso) são conferidas lá. No aparelho ficam só o nome do operador e o modo de leitura.
 */
const PREFS_KEY = 'checkeys.prefs'
const REFRESH_MS = 15_000

type Prefs = Pick<Estado, 'operador' | 'modo'>

function loadPrefs(): Prefs {
  const padrao: Prefs = { operador: 'Recepção', modo: 'qr' }
  try {
    const raw = localStorage.getItem(PREFS_KEY)
    if (!raw) return padrao
    const o = JSON.parse(raw) as Partial<Prefs>
    return { operador: o.operador || padrao.operador, modo: o.modo === 'nfc' ? 'nfc' : 'qr' }
  } catch {
    return padrao
  }
}

function savePrefs(p: Prefs) {
  try {
    localStorage.setItem(PREFS_KEY, JSON.stringify(p))
  } catch {
    /* armazenamento indisponível */
  }
}

export interface Actions {
  setOperador(nome: string): void
  setModo(modo: ModoLeitura): void
  /** Rejeita com {@link ApiError} quando o back-end recusa (sem reserva ativa, não é o titular, RN06). */
  retirar(chaveId: string, reservaId: string, metodo: Metodo): Promise<void>
  /** Resolve com os minutos de atraso calculados pelo back-end. */
  devolver(chaveId: string, metodo: Metodo): Promise<number>
  registrar(tipo: TipoMovimento, dados: Partial<Movimento> & { metodo: Metodo }): void
  novaReserva(dados: NovaReservaBody): Promise<void>
  cancelarReserva(id: string): void
  gerarExemplos(): void
  renomearSala(salaId: string, nome: string): void
  novoCodigo(chaveId: string): Promise<string>
  vincularNfc(chaveId: string, serial: string | null): void
  restaurar(): void
}

interface StoreValue {
  state: Estado
  actions: Actions
}

const StoreContext = createContext<StoreValue | null>(null)

const trocarChave = (lista: Chave[], k: Chave) => lista.map((c) => (c.id === k.id ? k : c))
const comMovimento = (lista: Movimento[], m: Movimento) => [m, ...lista.filter((x) => x.id !== m.id)]

export function StoreProvider({ children }: { children: ReactNode }) {
  const toast = useToast()
  const [dados, setDados] = useState<Snapshot | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [prefs, setPrefs] = useState<Prefs>(loadPrefs)
  const prefsRef = useRef(prefs)
  prefsRef.current = prefs
  const dadosRef = useRef(dados)
  dadosRef.current = dados

  useEffect(() => savePrefs(prefs), [prefs])

  const refresh = useCallback(async () => {
    try {
      setDados(await api.estado())
      setErro(null)
    } catch (e) {
      setErro(e instanceof Error ? e.message : String(e))
    }
  }, [])

  /* Carga inicial e atualização periódica, para mais de um aparelho ver a mesma bancada. */
  useEffect(() => {
    void refresh()
    const t = window.setInterval(() => document.visibilityState === 'visible' && void refresh(), REFRESH_MS)
    const onVisible = () => document.visibilityState === 'visible' && void refresh()
    document.addEventListener('visibilitychange', onVisible)
    return () => {
      window.clearInterval(t)
      document.removeEventListener('visibilitychange', onVisible)
    }
  }, [refresh])

  const patch = useCallback((f: (d: Snapshot) => Snapshot) => setDados((d) => (d ? f(d) : d)), [])

  /** Ações sem retorno para a tela: mostra o erro do servidor, se houver, e recarrega o estado. */
  const run = useCallback(
    (p: Promise<unknown>) => {
      p.catch((e: unknown) => toast(e instanceof Error ? e.message : 'Não foi possível salvar no servidor.')).finally(() => void refresh())
    },
    [toast, refresh],
  )

  const actions = useMemo<Actions>(
    () => ({
      setOperador: (nome) => setPrefs((p) => ({ ...p, operador: nome.trim().slice(0, 40) || p.operador })),
      setModo: (modo) => setPrefs((p) => ({ ...p, modo })),
      retirar: async (chaveId, reservaId, metodo) => {
        const r = dadosRef.current?.reservas.find((x) => x.id === reservaId)
        if (!r) throw new ApiError(404, 'nao_encontrada', 'Reserva não encontrada.')
        try {
          const res = await api.retirada({ chaveId, reservaId, matricula: r.matricula, metodo, operador: prefsRef.current.operador })
          patch((d) => ({ ...d, chaves: trocarChave(d.chaves, res.chave), movimentos: comMovimento(d.movimentos, res.movimento) }))
        } finally {
          void refresh()
        }
      },
      devolver: async (chaveId, metodo) => {
        try {
          const res = await api.devolucao({ chaveId, metodo, operador: prefsRef.current.operador })
          patch((d) => ({ ...d, chaves: trocarChave(d.chaves, res.chave), movimentos: comMovimento(d.movimentos, res.movimento) }))
          return res.atrasoMin
        } finally {
          void refresh()
        }
      },
      registrar: (tipo, dados) =>
        run(
          api.ocorrencia({ ...dados, tipo, operador: prefsRef.current.operador }).then((m) =>
            patch((d) => ({ ...d, movimentos: comMovimento(d.movimentos, m) })),
          ),
        ),
      novaReserva: async (dados) => {
        const r: Reserva = await api.novaReserva(dados)
        patch((d) => ({ ...d, reservas: [...d.reservas, r] }))
        void refresh()
      },
      cancelarReserva: (id) => run(api.cancelarReserva(id)),
      gerarExemplos: () => run(api.gerarExemplos()),
      renomearSala: (salaId, nome) => run(api.renomearSala(salaId, nome)),
      novoCodigo: async (chaveId) => {
        const k = await api.novoCodigo(chaveId)
        patch((d) => ({ ...d, chaves: trocarChave(d.chaves, k) }))
        return k.codigo
      },
      vincularNfc: (chaveId, serial) => run(api.vincularNfc(chaveId, serial)),
      restaurar: () => run(api.restaurar().then(setDados)),
    }),
    [patch, refresh, run],
  )

  const state = useMemo<Estado | null>(() => (dados ? { ...prefs, ...dados } : null), [dados, prefs])
  const value = useMemo(() => (state ? { state, actions } : null), [state, actions])

  if (!value) return <Carregando erro={erro} onRetry={() => void refresh()} />
  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>
}

function Carregando({ erro, onRetry }: { erro: string | null; onRetry: () => void }) {
  return (
    <Box sx={{ minHeight: '100dvh', display: 'grid', placeItems: 'center', p: 3 }}>
      {erro ? (
        <Stack spacing={2} alignItems="center" sx={{ maxWidth: 360, textAlign: 'center' }}>
          <Typography variant="h6">Não foi possível carregar o Checkeys</Typography>
          <Typography variant="body2" color="text.secondary">
            {erro}
          </Typography>
          <Button variant="contained" onClick={onRetry}>
            Tentar de novo
          </Button>
        </Stack>
      ) : (
        <CircularProgress aria-label="Carregando" />
      )}
    </Box>
  )
}

export function useStore() {
  const ctx = useContext(StoreContext)
  if (!ctx) throw new Error('useStore fora do StoreProvider')
  return ctx
}

/** Relógio que atualiza a tela de tempos em tempos (atrasos, reservas em andamento). */
export function useNow(intervalMs = 30_000) {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const t = window.setInterval(() => setNow(Date.now()), intervalMs)
    return () => window.clearInterval(t)
  }, [intervalMs])
  return now
}
