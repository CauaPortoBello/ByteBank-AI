# Endpoints — ByteBank AI

Base: `http://localhost:8080` · Swagger UI: `/swagger-ui.html` · OpenAPI JSON: `/v3/api-docs` · Saúde: `/actuator/health`

Se `BYTEBANK_API_KEY` estiver definida, envie `X-API-Key: <chave>` em todas as chamadas a `/api/**`.

## Transações

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/v1/transactions` | Registra receita ou despesa → `201` + `Location` |
| `GET` | `/api/v1/transactions/{id}` | Consulta por ID (UUID) |
| `GET` | `/api/v1/transactions` | Lista paginada, mais recentes primeiro |

**POST body**

```json
{ "description": "Compras no supermercado", "amount": 85.50, "type": "DESPESA", "category": "Alimentação", "date": "2026-12-09" }
```

| Campo | Regras |
|---|---|
| `description` | obrigatório, ≤ 255 caracteres |
| `amount` | obrigatório, > 0, até 9 dígitos inteiros e 2 casas decimais |
| `type` | `RECEITA` ou `DESPESA` (sem diferenciar maiúsculas) |
| `category` | obrigatório, ≤ 60 caracteres. "Alimentação" e "alimentacao" são a mesma categoria |
| `date` | opcional (`yyyy-MM-dd`), padrão hoje; não pode ser futura nem anterior a 2000-01-01 |

**GET lista — parâmetros:** `type`, `category`, `from`, `to` (datas `yyyy-MM-dd`), `page` (≥ 0, padrão 0), `size` (1–100, padrão 20).

## Resumos financeiros

Todos aceitam `period` (`TODAY`, `YESTERDAY`, `THIS_WEEK`, `LAST_7_DAYS`, `THIS_MONTH`, `LAST_MONTH`, `THIS_YEAR`, `ALL_TIME`)
**ou** `from`/`to`. Datas explícitas têm prioridade. Sem período = todo o histórico.

| Método | Caminho | Descrição |
|---|---|---|
| `GET` | `/api/v1/finance/balance` | Receitas, despesas e saldo |
| `GET` | `/api/v1/finance/totals?type=DESPESA&category=Transporte` | Soma por tipo e categoria (sem categoria: inclui `byCategory`) |
| `GET` | `/api/v1/finance/summary` | Resumo: totais, saldo, nº de transações, totais por categoria |
| `GET` | `/api/v1/finance/history` | Totais por mês (mais recente primeiro) |

## Assistente de IA

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| `GET` | `/api/v1/assistant/status` | — | `{mode, simulated, description}` |
| `POST` | `/api/v1/assistant/chat` | `{"message": "..."}` (≤ 500 caracteres) | JSON `{reply, mode, simulated}` |
| `POST` | `/api/v1/assistant/chat/speech` | `{"message": "..."}` | **áudio** (MP3 no modo real) |

## Áudio e transcrição

`multipart/form-data`, campo `file` (formatos: `mp3, mp4, mpeg, mpga, m4a, wav, webm, ogg, flac`; padrão 5 MB).
Campo opcional `simulatedTranscript` — **somente no modo simulado**.

| Método | Caminho | Resposta |
|---|---|---|
| `POST` | `/api/v1/assistant/audio` | JSON `{transcript, reply, mode, simulated}` |
| `POST` | `/api/v1/assistant/audio/speech` | **áudio** com a resposta (fluxo completo: áudio → texto → IA/ferramentas → voz) |

Cabeçalhos das respostas em áudio: `Content-Type` (`audio/mpeg`, ou `audio/wav` no modo simulado), `X-AI-Mode`,
`X-Reply-Text` e `X-Transcript` (estes dois em *URL-encoding*, truncados em 300 caracteres).

## Formato padrão de erro

```json
{
  "timestamp": "2026-12-09T15:00:00.123Z",
  "status": 422,
  "error": "Unprocessable Entity",
  "code": "VALIDATION_ERROR",
  "message": "A transação não passou na validação financeira.",
  "path": "/api/v1/transactions",
  "details": ["O valor deve ser maior que zero."]
}
```

| HTTP | `code` | Quando |
|---|---|---|
| 400 | `INVALID_REQUEST` | JSON inválido, validação de campos, parâmetros inválidos, mensagem vazia/longa, parte `file` ausente |
| 400 | `AUDIO_EMPTY_FILE` | Arquivo de áudio vazio |
| 401 | `UNAUTHORIZED` | `X-API-Key` ausente/inválida (quando configurada) |
| 404 | `TRANSACTION_NOT_FOUND` / `NOT_FOUND` | ID inexistente / rota inexistente |
| 405 | `METHOD_NOT_ALLOWED` | Método HTTP não suportado |
| 413 | `AUDIO_FILE_TOO_LARGE` | Áudio acima do limite |
| 415 | `AUDIO_UNSUPPORTED_FORMAT` / `AUDIO_INVALID_CONTENT` / `UNSUPPORTED_MEDIA_TYPE` | Extensão/Content-Type não aceitos; conteúdo não condiz com a extensão |
| 422 | `VALIDATION_ERROR` | Regra financeira violada (valor, data, categoria, tipo, período inválido, ID malformado) |
| 429 | `RATE_LIMITED` | Limite de requisições (cabeçalho `Retry-After`) |
| 502 | `TRANSCRIPTION_ERROR` / `AI_PROVIDER_ERROR` | Falha do provedor de IA (rede, quota, credencial, resposta vazia) |
| 500 | `INTERNAL_ERROR` | Erro inesperado (sem detalhes internos) |

## Ferramentas expostas ao modelo (Tool Calling)

| Ferramenta | Tipo | Caso de uso |
|---|---|---|
| `register_income` | escrita | `RegisterTransactionUseCase` (RECEITA) |
| `register_expense` | escrita | `RegisterTransactionUseCase` (DESPESA) |
| `get_balance` | leitura | `GetBalanceUseCase` |
| `get_expenses` | leitura | `GetTotalsUseCase` (DESPESA, por categoria/período) |
| `get_income` | leitura | `GetTotalsUseCase` (RECEITA) |
| `list_recent_transactions` | leitura | `GetRecentTransactionsUseCase` |
| `get_financial_summary` | leitura | `GetFinancialSummaryUseCase` |
