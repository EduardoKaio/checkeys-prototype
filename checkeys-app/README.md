# Checkeys

Sistema da recepção do SEPA (UFRN) para registrar a retirada e a devolução das chaves das 17 salas, por QR Code ou NFC.
Projeto do Grupo 6 (Projetos SEPA): Allyson, Giliardo, Gustavo, Kaio, Renato e Sávio.

Esta versão é o front-end do MVP em **React + TypeScript + Material UI (Material Design)**, pronta para publicar na Vercel.
Os dados (salas, chaves, reservas e histórico) vêm da API em Spring Boot + PostgreSQL, na pasta `backend/` deste repositório. As reservas do Módulo de Reservas ainda são simuladas, agora no banco.

## O que já funciona

- **Leitura por QR Code com a câmera ao vivo.** A tela "Ler chave" abre a câmera traseira e lê o QR sozinha, sem tirar foto. Tem lanterna (quando o celular permite) e troca de câmera.
  - No Chrome do Android usa o leitor nativo do navegador.
  - Nos outros navegadores (iPhone, Firefox, computador) usa o ZXing em WebAssembly, que já vem dentro do app.
- **Leitura por NFC** (Chrome para Android): lê a tag do chaveiro, grava o código numa tag nova e vincula uma tag que já existe.
- **Retirada e devolução automáticas:** se a chave está na bancada, a leitura vira retirada; se está em uso, vira devolução.
- **Confirmação do titular:** mostra a reserva ativa (titular, matrícula, horário) e pergunta se quem está no balcão é o titular.
- **Bloqueios:** sem reserva ativa, a chave não sai. Se não for o titular, a tentativa fica registrada.
- **Atrasos:** o painel destaca as chaves que passaram do horário, e a devolução registra os minutos de atraso.
- **Painel das 17 salas, reservas do dia, histórico com filtros e busca, cadastro das chaves e folha de etiquetas para imprimir.**
- **Leitura por foto e código digitado**, para quando a câmera não estiver disponível.
- **Link direto da chave:** `https://seu-app.vercel.app/?k=CHK-C40E57` abre o sistema já lendo a chave. Na folha de etiquetas dá para gerar QR Codes com esse link, assim a câmera comum do celular abre o Checkeys direto.

Os códigos das chaves (CHK-7F3A9C, CHK-2B81D4, ...) são os mesmos da folha de etiquetas de exemplo em PDF.

## Rodar no computador

O app depende da API em `../backend`. O passo a passo completo (banco, API, front-end e teste no celular por túnel HTTPS) está no [README da raiz do repositório](../README.md#como-rodar).

Com a API rodando em `localhost:8080`:

```bash
npm install
npm run dev
```

Abra http://localhost:5173. No computador a câmera funciona em `localhost`.
No celular, a câmera e o NFC só funcionam com HTTPS (veja "No celular" no README da raiz).

## Publicar na Vercel

**Pelo site (mais fácil):**

1. Suba esta pasta para um repositório no GitHub.
2. Em https://vercel.com, clique em **Add New > Project** e importe o repositório.
3. A Vercel detecta o Vite sozinha. Clique em **Deploy**.
4. Em um minuto o sistema fica no ar num endereço HTTPS como `https://checkeys.vercel.app`.

**Pelo terminal:**

```bash
npm i -g vercel
vercel        # primeira publicação (responda às perguntas)
vercel --prod # publica em produção
```

O arquivo `vercel.json` já configura o build, as rotas do React e a permissão de câmera.
Para o app publicado acessar os dados, defina `VITE_API_URL` com o endereço HTTPS da API (veja "Front-end na Vercel" no README da raiz).

## Estrutura

```
src/
  App.tsx                 rotas e link direto (?k=)
  theme.ts                tema Material (claro), paleta e cores de status
  data/api.ts             chamadas à API (Spring Boot)
  data/store.tsx          estado vindo da API e ações (retirar, devolver, reservas, chaves)
  data/queries.ts         regras de consulta (reserva ativa, atraso, status)
  flow/FlowProvider.tsx   o que acontece depois de uma leitura
  flow/sheets.tsx         telas de confirmação (retirada, devolução, sala, chave...)
  components/QrScanner.tsx  câmera ao vivo e leitura do QR Code
  components/NfcPanel.tsx   leitura NFC
  lib/scanner.ts          leitor de QR (nativo ou ZXing) e leitura por foto
  pages/                  Painel, Ler, Reservas, Histórico, Chaves, Etiquetas, Ajustes
```

## API (Spring Boot + PostgreSQL)

As ações de `src/data/store.tsx` chamam a API pelo `src/data/api.ts`. Em desenvolvimento o Vite repassa `/api` para `http://localhost:8080`; em outro endereço, defina `VITE_API_URL` (veja `.env.example`).
O código do back-end fica em `../backend` (Flyway cria as tabelas e o seed das 17 salas e 34 chaves; as reservas de exemplo são criadas na primeira inicialização).

Datas vão em milissegundos (epoch) e enums em minúsculas, como em `src/types.ts`. Os erros voltam como ProblemDetail, com `detail` (mensagem para o operador) e `codigo`.

| Ação no app | Endpoint |
| --- | --- |
| Carga inicial e atualização a cada 15 s | `GET /api/estado` (salas, chaves, reservas e histórico recente) |
| Listar chaves | `GET /api/chaves` |
| Ler uma chave pelo código | `GET /api/chaves/codigo/{codigo}` (404 se não reconhecida) |
| Reservas do dia | `GET /api/reservas?data=AAAA-MM-DD` |
| Reserva ativa da sala | `GET /api/reservas/ativa?sala={salaId}` (204 se não houver) |
| Nova reserva (simulada) | `POST /api/reservas` com `{ salaId, titular, matricula, email, inicio, fim }` |
| Cancelar reserva / gerar exemplos | `POST /api/reservas/{id}/cancelar` · `POST /api/reservas/exemplos` |
| Registrar retirada | `POST /api/movimentacoes/retirada` com `{ chaveId, reservaId, matricula, metodo, operador }` |
| Registrar devolução | `POST /api/movimentacoes/devolucao` com `{ chaveId, metodo, operador }` → `{ atrasoMin, chave, movimento }` |
| Registrar ocorrência (negada, bloqueada, desconhecida) | `POST /api/movimentacoes/ocorrencia` |
| Histórico | `GET /api/movimentacoes?sala=&pessoa=&data=` |
| Novo código / vincular tag NFC | `PUT /api/chaves/{id}/codigo` · `PUT /api/chaves/{id}/nfc` com `{ serial }` |
| Renomear sala | `PUT /api/salas/{id}` com `{ nome }` |
| Restaurar dados de exemplo | `POST /api/demo/restaurar` |

Regras conferidas no back-end, mesmo que o app já tenha mostrado a tela certa:

- **Retirada só com reserva ativa** (confirmada e dentro do horário) da mesma sala. Se não houver, responde `422` com `codigo: sem_reserva_ativa` e grava uma ocorrência **bloqueada**.
- **Só o titular retira:** a `matricula` enviada precisa ser a da reserva. Se não for, responde `403` com `codigo: nao_titular` e grava uma ocorrência **negada**.
- **Chave principal e reserva (RN06):** a reserva só sai com a principal atrasada ou extraviada, e cada reserva retira uma chave só. Se a regra recusar, responde `409` com `codigo: regra_chave_reserva`.
- **Atraso na devolução:** o back-end calcula os minutos depois do fim da reserva e grava em `atraso_min`. O atraso não cancela a reserva.

## Dados de exemplo

Em **Ajustes > Restaurar dados de exemplo**, o banco volta ao cenário da demonstração, com horários a partir do momento atual (o mesmo cenário é criado na primeira vez que a API sobe com o banco vazio):

- **Sala 03:** reserva ativa da Ana Beatriz (retirada).
- **Sala 14:** chave com a Júlia e reserva já encerrada (devolução com atraso).
- **Sala 12:** reserva cancelada (retirada bloqueada).
- **CHK-9A9A9A:** etiqueta que não pertence a nenhuma chave (aviso de chave não reconhecida).
