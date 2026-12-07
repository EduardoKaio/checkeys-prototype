# Checkeys

Retirada e devolução das chaves das 17 salas do SEPA (UFRN) por QR Code ou NFC.
Projeto do Grupo 6 (Projetos SEPA): Allyson, Giliardo, Gustavo, Kaio, Renato e Sávio.

```
checkeys-app/   front-end (React + Vite + Material UI)    → detalhes em checkeys-app/README.md
backend/        API (Spring Boot + PostgreSQL + Flyway)   → contrato da API em checkeys-app/README.md
```

## Como rodar com Docker

Precisa só do **Docker** com o Compose (Docker Desktop no Windows e macOS). Não precisa de Java, Node nem Postgres na máquina.

```bash
git clone https://github.com/EduardoKaio/checkeys-prototype.git
cd checkeys-prototype
docker compose up -d --build
```

O primeiro build demora alguns minutos (baixa as imagens e as dependências do Maven e do npm). Depois que subir:

| Serviço | Endereço | O que é |
| --- | --- | --- |
| `frontend` | http://localhost:3000 | build do Vite servido pelo Nginx, que repassa `/api` para a API |
| `backend` | http://localhost:8080/api/chaves | API Spring Boot (deve listar as 34 chaves) |
| `mailpit` | http://localhost:8025 | caixa de e-mail de teste com os avisos de atraso |
| `db` | `localhost:15432` | PostgreSQL 17, banco `checkeys`, usuário e senha `postgres` |

O Postgres do compose fica na porta 15432 para não brigar com um Postgres instalado na máquina. Os dados ficam no volume `db-data` e sobrevivem a `docker compose down`.

Comandos úteis:

```bash
docker compose ps                 # estado dos containers (backend e frontend ficam "healthy")
docker compose logs -f backend    # logs da API
docker compose up -d --build      # recompila depois de mudar o código
docker compose down               # para tudo e mantém o banco
docker compose down -v            # para tudo e apaga o banco (o Flyway recria na próxima subida)
```

### Configuração (.env)

Sem `.env` o compose usa os valores padrão. Para mudar portas, senha do banco, CORS ou e-mail, copie o modelo e edite:

```bash
cp .env.example .env
```

No Windows (PowerShell): `Copy-Item .env.example .env`. O `.env` está no `.gitignore` e não deve ser commitado.

| Variável | Padrão | Para quê |
| --- | --- | --- |
| `FRONT_PORT` / `API_PORT` / `POSTGRES_PORT` | `3000` / `8080` / `15432` | portas no computador |
| `MAILPIT_SMTP_PORT` / `MAILPIT_UI_PORT` | `1025` / `8025` | portas do Mailpit |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `checkeys` / `postgres` / `postgres` | banco criado no primeiro `up` |
| `CORS_ORIGINS` | `http://localhost:5173,https://*.vercel.app` | origens liberadas na API |
| `VITE_API_URL` | vazio | endereço da API embutido no build do front (vazio = `/api` pelo Nginx) |
| `MAIL_*` | Mailpit do compose | SMTP dos avisos (ver [Avisos de devolução por e-mail](#avisos-de-devolução-por-e-mail)) |

Mudar `POSTGRES_PASSWORD` depois do primeiro `up` não altera o banco já criado: rode `docker compose down -v` antes.

### Celular com Docker

Abra um túnel HTTPS para o front-end do compose (detalhes do cloudflared em [No celular](#4-no-celular)):

```bash
cloudflared tunnel --url http://localhost:3000
```

As chamadas à API passam pelo mesmo túnel, porque o Nginx do container repassa `/api` para o `backend`.

## Como rodar sem Docker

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

Ou só o banco do compose, na porta 15432:

```bash
docker compose up -d db
DB_URL=jdbc:postgresql://localhost:15432/checkeys ./mvnw spring-boot:run   # no passo 2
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

### Câmera e NFC: onde funcionam

O navegador só libera a câmera e o NFC em **contexto seguro**: HTTPS ou `localhost`. A exigência vem do navegador, não do projeto. Em qualquer publicação real (Vercel, servidor) o app já está em HTTPS, então isso só importa no desenvolvimento.

| Onde o app é aberto | Câmera (QR) | NFC |
| --- | --- | --- |
| Computador, em `http://localhost:5173` | funciona, com a webcam | o computador não tem leitor |
| Celular, em `http://192.168.x.x:5173` (IP da rede) | bloqueada | bloqueado |
| Celular, por HTTPS (túnel, Vercel, servidor) | funciona | funciona no Chrome para Android |
| Celular, em `http://localhost:5173` via cabo USB | funciona | funciona no Chrome para Android |

- **Webcam no computador:** abra `http://localhost:5173` e aponte a webcam para uma etiqueta impressa (ou aberta na tela do celular). Não use o IP da máquina.
- **NFC:** o Web NFC só existe no **Chrome para Android**. No iPhone não funciona em nenhum navegador, nem com HTTPS.

### 4. No celular

Para testar no celular, há três caminhos. Para a apresentação, use o túnel (o primeiro).

**Túnel HTTPS (recomendado).** Crie um túnel HTTPS para o front-end com o [cloudflared](https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/downloads/). Não precisa de conta.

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

**Cabo USB (só Android, sem internet).** Ative a depuração USB no celular e conecte-o ao computador. No Chrome do computador, abra `chrome://inspect`, entre em *Port forwarding* e adicione `5173` → `localhost:5173`. No Chrome do celular, abra `http://localhost:5173`. Como para o celular o endereço é `localhost`, a câmera e o NFC funcionam sem HTTPS. A aba `chrome://inspect` precisa ficar aberta no computador.

**Liberar o IP no Chrome do celular.** No celular, abra `chrome://flags/#unsafely-treat-insecure-origin-as-secure`, adicione `http://<IP-do-computador>:5173`, ative a opção e reinicie o Chrome. Depois abra esse endereço. Funciona, mas precisa ser feito em cada aparelho, e o celular precisa estar na mesma rede do computador.

### Front-end na Vercel

O endereço já divulgado na Vercel continua com a versão anterior, que roda só no navegador e guarda os dados no próprio aparelho. Ele está fixado na branch `prototipo-front`, e por isso não muda quando a `main` recebe esta versão com API.

Esta versão, se publicada na Vercel, roda no navegador do celular e não enxerga a API que está em `localhost`. Ela só funciona se a API tiver um endereço HTTPS público:

1. Exponha a API: `cloudflared tunnel --url http://localhost:8080` (ou publique a API num servidor).
2. Na Vercel, em **Settings > Environment Variables**, defina `VITE_API_URL=https://<endereço-da-api>`.
3. Faça um novo deploy. A variável entra no build, então cada mudança de endereço pede um novo deploy.

O CORS da API já libera `https://*.vercel.app`. Para a apresentação, o túnel para o front-end (passo 4) é mais simples, porque não depende da Vercel.


### Avisos de devolução por e-mail

A cada minuto a API verifica chaves em uso cuja reserva terminou. O aviso identifica a sala e o horário de encerramento no fuso `checkeys.zone` e pede a devolução na recepção. O histórico registra `aviso_atraso` depois da aceitação pelo servidor SMTP. A ocorrência é identificada pela chave, reserva e instante da retirada; outra retirada pode gerar outro aviso. Falhas de SMTP são tentadas novamente na próxima execução enquanto a chave continuar em uso.

Para desenvolvimento, execute `docker compose up -d mailpit` na raiz e acesse http://localhost:8025. A API usa `localhost:1025` por padrão, sem autenticação. O Mailpit captura mensagens localmente e não as entrega aos destinatários reais.

Para demonstração com Gmail, configure no ambiente `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USERNAME` com a conta, `MAIL_PASSWORD` com uma senha de app, `MAIL_FROM` com o endereço remetente, `MAIL_SMTP_AUTH=true` e `MAIL_SMTP_STARTTLS=true`. A conta deve permitir senhas de app. Não salve credenciais no repositório. Para voltar ao Mailpit, remova essas variáveis ou ajuste host, porta, autenticação e TLS.

O bloqueio da chave e a restrição no banco impedem envios simultâneos em condições normais e preservam o controle após reinícios. SMTP não participa da transação do banco: se o servidor aceitar a mensagem e a aplicação cair ou a confirmação se perder antes do commit, uma nova tentativa pode duplicar o e-mail. A aceitação SMTP também não garante entrega na caixa do destinatário. Durante o envio, a devolução da mesma chave aguarda o bloqueio, sujeito aos timeouts SMTP configurados.
