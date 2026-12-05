# Checkeys

Retirada e devolução das chaves das 17 salas do SEPA (UFRN) por QR Code ou NFC.
Projeto do Grupo 6 (Projetos SEPA): Allyson, Giliardo, Gustavo, Kaio, Renato e Sávio.

```
checkeys-app/   front-end (React + Vite + Material UI)    → detalhes em checkeys-app/README.md
backend/        API (Spring Boot + PostgreSQL + Flyway)   → contrato da API em checkeys-app/README.md
```

## Como rodar

Os comandos abaixo são para Linux (e macOS). No Windows (PowerShell), troque `./mvnw` por `.\mvnw.cmd` e defina variáveis de ambiente com `$env:NOME = "valor"` antes do comando, em vez de `NOME=valor comando`.

Precisa de:

- **Java 21 ou mais novo.** O Maven não precisa ser instalado, porque o `./mvnw` baixa sozinho.
- **Node.js 20 ou mais novo.**
- **PostgreSQL**, instalado na máquina ou em Docker.

### 1. Banco de dados

A API usa o banco `checkeys`.

Com o Postgres instalado:

```bash
createdb -U postgres checkeys
```

Ou em Docker:

```bash
docker run -d --name checkeys-db -p 5432:5432 \
  -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=checkeys postgres:17
```

Não precisa criar tabelas. O Flyway cria tudo e cadastra as 17 salas e as 34 chaves. As reservas de exemplo são criadas na primeira vez que a API sobe.

### 2. API (porta 8080)

```bash
cd backend
./mvnw spring-boot:run
```

Se der `Permission denied`, rode `chmod +x mvnw` uma vez.

Por padrão a API conecta em `localhost:5432` com usuário e senha `postgres`. Para mudar, use variáveis de ambiente:

| Variável | Padrão |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/checkeys` |
| `DB_USER` / `DB_PASSWORD` | `postgres` / `postgres` |
| `PORT` | `8080` |
| `CORS_ORIGINS` | `http://localhost:5173,https://*.vercel.app` |

Para conferir se subiu, abra http://localhost:8080/api/chaves no navegador: devem aparecer as 34 chaves.
Para rodar os testes: `./mvnw test`. Eles não precisam de banco, porque usam repositórios simulados (Mockito).

### 3. Front-end (porta 5173)

Em outro terminal:

```bash
cd checkeys-app
npm install
npm run dev
```

Abra http://localhost:5173. O Vite repassa as chamadas `/api` para a API, e no computador a câmera funciona em `localhost`.

Se a API não estiver em `localhost:8080` (por exemplo, num container chamado `backend`), avise o Vite:

```bash
API_PROXY_TARGET=http://backend:8080 npm run dev
```

### 4. No celular

A câmera e o NFC só funcionam com HTTPS. Para testar no celular, crie um túnel HTTPS para o front-end com o [cloudflared](https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/downloads/). Não precisa de conta.

Com Docker (Linux):

```bash
docker run --rm --network host cloudflare/cloudflared:latest tunnel --url http://localhost:5173
```

Sem Docker (Linux x86-64):

```bash
curl -L -o cloudflared https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-linux-amd64
chmod +x cloudflared
./cloudflared tunnel --url http://localhost:5173
```

No Windows: `winget install --id Cloudflare.cloudflared` e depois `cloudflared tunnel --url http://localhost:5173`.

O cloudflared mostra um endereço como `https://palavras-aleatorias.trycloudflare.com`. Abra esse endereço no celular. As chamadas à API passam pelo mesmo túnel, porque o Vite as repassa para a porta 8080. Por isso a API, o `npm run dev` e o túnel precisam ficar abertos ao mesmo tempo.

O endereço muda cada vez que o túnel é aberto.

### Front-end na Vercel

O endereço já divulgado na Vercel continua com a versão anterior, que roda só no navegador e guarda os dados no próprio aparelho. Ele está fixado na branch `prototipo-front`, e por isso não muda quando a `main` recebe esta versão com API.

Esta versão, se publicada na Vercel, roda no navegador do celular e não enxerga a API que está em `localhost`. Ela só funciona se a API tiver um endereço HTTPS público:

1. Exponha a API: `cloudflared tunnel --url http://localhost:8080` (ou publique a API num servidor).
2. Na Vercel, em **Settings > Environment Variables**, defina `VITE_API_URL=https://<endereço-da-api>`.
3. Faça um novo deploy. A variável entra no build, então cada mudança de endereço pede um novo deploy.

O CORS da API já libera `https://*.vercel.app`. Para a apresentação, o túnel para o front-end (passo 4) é mais simples, porque não depende da Vercel.
