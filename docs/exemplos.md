# Exemplos de uso

Os exemplos usam `curl` (no Windows use Git Bash ou `curl.exe`). Se `BYTEBANK_API_KEY` estiver definida, acrescente
`-H "X-API-Key: SUA_CHAVE"`.

> **Sobre os exemplos de resposta.** Os trechos marcados como *modo simulado* foram gerados executando de verdade o
> `SimulatedFinancialAssistant` com um relógio fixo em 09/12/2026 (os `id`s mudam a cada execução).
> Os trechos do modo `OPENAI` são **ilustrativos**: a redação do modelo varia a cada chamada.

## 1. API REST

```bash
# Registrar uma despesa
curl -s -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -d '{"description":"Compras no supermercado","amount":85.50,"type":"DESPESA","category":"Alimentação","date":"2026-12-09"}'
```

```json
{
  "id": "0b8f3e0c-4a53-4a8e-9c53-6b4f0f5f7a11",
  "description": "Compras no supermercado",
  "amount": 85.50,
  "type": "DESPESA",
  "category": "Alimentação",
  "date": "2026-12-09",
  "createdAt": "2026-12-09T15:00:00.123456Z"
}
```

```bash
# Registrar uma receita
curl -s -X POST http://localhost:8080/api/v1/transactions -H "Content-Type: application/json" \
  -d '{"description":"Salário de dezembro","amount":2500,"type":"RECEITA","category":"Salário"}'

# Consultar por ID
curl -s http://localhost:8080/api/v1/transactions/0b8f3e0c-4a53-4a8e-9c53-6b4f0f5f7a11

# Listar com filtros e paginação
curl -s "http://localhost:8080/api/v1/transactions?type=DESPESA&category=alimentacao&from=2026-12-01&to=2026-12-31&page=0&size=10"

# Saldo, totais, resumo e histórico
curl -s "http://localhost:8080/api/v1/finance/balance"
curl -s "http://localhost:8080/api/v1/finance/balance?period=THIS_MONTH"
curl -s "http://localhost:8080/api/v1/finance/totals?type=DESPESA&category=Transporte"
curl -s "http://localhost:8080/api/v1/finance/summary?period=LAST_MONTH"
curl -s "http://localhost:8080/api/v1/finance/history"
```

Resposta de `/api/v1/finance/summary?period=THIS_MONTH` (ilustrativa):

```json
{
  "from": "2026-12-01", "to": "2026-12-31",
  "totalIncome": 2500.00, "totalExpense": 135.50, "balance": 2364.50,
  "transactionCount": 3,
  "expensesByCategory": { "Alimentação": 135.50 },
  "incomeByCategory": { "Salário": 2500.00 }
}
```

Erro de validação financeira (`422`):

```bash
curl -s -X POST http://localhost:8080/api/v1/transactions -H "Content-Type: application/json" \
  -d '{"description":"x","amount":10,"type":"DESPESA","category":"Outros","date":"2099-01-01"}'
```

```json
{
  "timestamp": "2026-12-09T15:00:00.123Z",
  "status": 422,
  "error": "Unprocessable Entity",
  "code": "VALIDATION_ERROR",
  "message": "A transação não passou na validação financeira.",
  "path": "/api/v1/transactions",
  "details": ["A data não pode estar no futuro."]
}
```

## 2. Assistente por texto

```bash
curl -s -X POST http://localhost:8080/api/v1/assistant/chat \
  -H "Content-Type: application/json" \
  -d '{"message":"Registrei um gasto de 85 reais no supermercado hoje."}'
```

Modo `OPENAI` (ilustrativo):

```json
{ "reply": "Pronto! Registrei uma despesa de R$ 85,00 na categoria Supermercado em 09/12/2026.", "mode": "OPENAI", "simulated": false }
```

Modo simulado (real):

```json
{
  "reply": "[MODO SIMULADO — sem IA real] Registrei a despesa de R$ 85,00 na categoria Supermercado em 09/12/2026. (id 892a0253-abc2-4871-8671-163d8db94942)",
  "mode": "SIMULATED",
  "simulated": true
}
```

### Conversa completa no modo simulado (saída real)

```text
> Recebi 2500 reais de salário.
[MODO SIMULADO — sem IA real] Registrei a receita de R$ 2.500,00 na categoria Salário em 09/12/2026. (id ...)

> Gastei 50 reais com alimentação.
[MODO SIMULADO — sem IA real] Registrei a despesa de R$ 50,00 na categoria Alimentação em 09/12/2026. (id ...)

> Registrei um gasto de 85 reais no supermercado hoje.
[MODO SIMULADO — sem IA real] Registrei a despesa de R$ 85,00 na categoria Supermercado em 09/12/2026. (id ...)

> Gastei 30 reais com transporte ontem
[MODO SIMULADO — sem IA real] Registrei a despesa de R$ 30,00 na categoria Transporte em 08/12/2026. (id ...)

> Quanto gastei este mês?
[MODO SIMULADO — sem IA real] Você gastou R$ 165,00 neste mês. Por categoria: Supermercado R$ 85,00, Alimentação R$ 50,00, Transporte R$ 30,00.

> Quanto gastei com transporte?
[MODO SIMULADO — sem IA real] Você gastou R$ 30,00 em Transporte em todo o histórico.

> Qual é meu saldo atual?
[MODO SIMULADO — sem IA real] Seu saldo em todo o histórico é R$ 2.335,00 (receitas R$ 2.500,00 − despesas R$ 165,00).

> Mostre minhas últimas movimentações.
[MODO SIMULADO — sem IA real] Suas últimas 4 movimentações:   (nesta demo o relógio é fixo, então itens do mesmo dia aparecem em ordem de inserção; na execução real o desempate é pela hora de criação, mais recente primeiro)
- 09/12/2026 · Receita · R$ 2.500,00 · Salário
- 09/12/2026 · Despesa · R$ 50,00 · Alimentação
- 09/12/2026 · Despesa · R$ 85,00 · Supermercado
- 08/12/2026 · Despesa · R$ 30,00 · Transporte

> Gastei 0 reais com nada
[MODO SIMULADO — sem IA real] Não consegui concluir a operação: O valor deve ser maior que zero.

> Qual a capital da França?
[MODO SIMULADO — sem IA real] Não entendi o comando. Exemplos: "Gastei 50 reais com alimentação", ...
```

Resposta em voz a partir de texto (grava o áudio em arquivo e mostra os cabeçalhos):

```bash
curl -s -X POST http://localhost:8080/api/v1/assistant/chat/speech \
  -H "Content-Type: application/json" \
  -d '{"message":"Qual é meu saldo atual?"}' \
  -o resposta.mp3 -D -
```

```text
HTTP/1.1 200
X-AI-Mode: OPENAI
X-Reply-Text: Seu%20saldo%20atual%20%C3%A9%20R%24%202.335%2C00.
Content-Type: audio/mpeg
Content-Disposition: inline; filename="resposta.mp3"
```

## 3. Assistente por voz

Modo `OPENAI` (transcrição real):

```bash
# Resposta em texto
curl -s -X POST http://localhost:8080/api/v1/assistant/audio -F "file=@comando.mp3"

# Resposta em áudio (fluxo completo)
curl -s -X POST http://localhost:8080/api/v1/assistant/audio/speech -F "file=@comando.mp3" -o resposta.mp3 -D -
```

```json
{ "transcript": "Registrei um gasto de 85 reais no supermercado hoje.", "reply": "Despesa de R$ 85,00 registrada em Supermercado.", "mode": "OPENAI", "simulated": false }
```

Modo simulado — nenhuma transcrição real é feita; informe o texto que o áudio representa:

```bash
curl -s -X POST http://localhost:8080/api/v1/assistant/audio \
  -F "file=@qualquer.wav" \
  -F "simulatedTranscript=Recebi 300 reais de freelance"
```

Sem `simulatedTranscript` o servidor responde `400` com a mensagem
*"Modo simulado: nenhuma transcrição real é executada..."* — ele nunca inventa o texto do áudio.

Erros de áudio:

```bash
curl -s -X POST http://localhost:8080/api/v1/assistant/audio -F "file=@notas.txt"        # 415 AUDIO_UNSUPPORTED_FORMAT
curl -s -X POST http://localhost:8080/api/v1/assistant/audio -F "file=@falso.wav"        # 415 AUDIO_INVALID_CONTENT (não é WAV de verdade)
curl -s -X POST http://localhost:8080/api/v1/assistant/audio -F "file=@vazio.mp3"        # 400 AUDIO_EMPTY_FILE
curl -s -X POST http://localhost:8080/api/v1/assistant/audio -F "file=@gigante.mp3"      # 413 AUDIO_FILE_TOO_LARGE
```

## 4. Frases que o assistente real entende (via Tool Calling)

| Frase | Ferramenta acionada |
|---|---|
| "Gastei 50 reais com alimentação." | `register_expense` |
| "Recebi 2500 reais de salário." | `register_income` |
| "Quanto gastei este mês?" | `get_expenses(period=THIS_MONTH)` |
| "Quanto gastei com transporte?" | `get_expenses(category=Transporte)` |
| "Qual é meu saldo atual?" | `get_balance` |
| "Mostre minhas últimas movimentações." | `list_recent_transactions` |
| "Me dá um resumo do mês passado." | `get_financial_summary(period=LAST_MONTH)` |
