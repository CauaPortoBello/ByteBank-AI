# Arquitetura — ByteBank AI

O projeto segue a arquitetura em camadas descrita no README do módulo `05-spring-ai` da trilha da DIO
(domínio, aplicação e infraestrutura), com a regra de dependência apontando **sempre para dentro**.

```mermaid
flowchart TB
    subgraph INFRA["infrastructure (Spring, JPA, Spring AI, HTTP)"]
        direction TB
        HTTP["http: controllers, DTOs, filtros, ControllerAdvice"]
        AI["ai: assistant, tools (@Tool), transcription, speech"]
        PERSIST["persistence: entity, JpaRepository, adapter"]
        CFG["config: beans, propriedades, OpenAPI"]
    end
    subgraph APP["application (sem Spring)"]
        UC["usecase: Register, Get, List, Balance, Totals, Summary, History"]
        SVC["service: AssistantCommandService, AudioValidator, PeriodResolver"]
        PORT["port: FinancialAssistant, SpeechToText, TextToSpeech"]
    end
    subgraph DOM["domain (Java puro)"]
        MODEL["model: Transaction, Category, DateRange..."]
        REPO["repository: TransactionRepository (contrato)"]
        DSVC["service: TransactionFactory (validação financeira)"]
    end
    HTTP --> UC
    HTTP --> SVC
    AI --> UC
    AI -. implementa .-> PORT
    SVC --> PORT
    UC --> REPO
    UC --> DSVC
    PERSIST -. implementa .-> REPO
    UC --> MODEL
```

## Regras de dependência

| Camada | Pode depender de | Não pode depender de |
|---|---|---|
| `domain` | JDK | Spring, Spring AI, JPA, Jackson |
| `application` | `domain` | Spring, Spring AI, JPA, HTTP |
| `infrastructure` | `application`, `domain`, Spring, Spring AI, JPA | — |

Consequências práticas:

* **Os mesmos casos de uso** atendem os controllers REST e as ferramentas de IA. Não existe "caminho paralelo" da IA ao banco.
* A IA **nunca acessa o banco**: ela só chama métodos `@Tool`, que chamam casos de uso, que chamam o contrato `TransactionRepository`.
* O núcleo (`domain` + `application`) é testável com JUnit/Mockito puros, sem subir contexto Spring.
* Os casos de uso não usam `@Service`/`@Transactional`; são ligados no contêiner por `UseCaseConfig`. Cada caso de uso
  faz uma única operação de repositório que já é transacional no adaptador.

## Mapa de pacotes

```
dio.budgeting
├── domain
│   ├── model        Transaction, TransactionId, TransactionType, Category, DateRange, TransactionFilter,
│   │                Balance, Totals, FinancialSummary, MonthlyHistory, PagedResult
│   ├── repository   TransactionRepository
│   ├── service      TransactionFactory   (validação financeira centralizada)
│   └── exception    DomainValidationException, TransactionNotFoundException
├── application
│   ├── usecase      RegisterTransaction, GetTransaction, ListTransactions, GetRecentTransactions,
│   │                GetBalance, GetTotals, GetFinancialSummary, GetTransactionHistory
│   ├── service      AssistantCommandService, AudioValidator, PeriodResolver, PeriodPreset
│   ├── port         FinancialAssistant, SpeechToText, TextToSpeech, AudioInput, SpeechAudio, AssistantResult...
│   └── exception    AudioValidationException, AiProviderException, TranscriptionException, InvalidRequestException
└── infrastructure
    ├── http         controller | dto | advice (GlobalExceptionHandler) | filter (auditoria, rate limit, API key)
    ├── persistence  entity | repository (Spring Data) | adapter (TransactionRepositoryAdapter)
    ├── ai           assistant (SpringAi... e Simulated...) | tools | transcription | speech | config
    └── config       ByteBankProperties, UseCaseConfig, OpenApiConfig
```

## Fluxo de texto com Tool Calling

```mermaid
sequenceDiagram
    actor U as Usuário
    participant C as AssistantController
    participant S as AssistantCommandService
    participant A as SpringAiFinancialAssistant (ChatClient)
    participant M as Modelo (OpenAI)
    participant T as Ferramentas @Tool
    participant UC as Caso de uso
    participant DB as PostgreSQL

    U->>C: POST /api/v1/assistant/chat {"message": "Gastei 50 reais com alimentação."}
    C->>S: chat(message)
    S->>S: valida/normaliza a mensagem
    S->>A: ask(message)
    A->>M: prompt de sistema + mensagem + definição das ferramentas
    M-->>A: tool_call register_expense(description, amount=50, category="Alimentação")
    A->>T: registerExpense(...)
    T->>UC: RegisterTransactionUseCase.execute(...)
    UC->>UC: TransactionFactory valida (valor, data, categoria...)
    UC->>DB: INSERT transactions
    DB-->>UC: ok
    UC-->>T: Transaction
    T-->>A: ToolResult{success, message, data}
    A->>M: resultado da ferramenta
    M-->>A: resposta final em linguagem natural
    A-->>S: AssistantAnswer
    S-->>C: AssistantResult
    C-->>U: {"reply": "...", "mode": "OPENAI"}
```

O modelo pode encadear várias chamadas de ferramenta antes de responder; o Spring AI executa o laço
(pedido de ferramenta → execução → devolução do resultado) até o modelo produzir a resposta final.

## Fluxo de voz

```mermaid
flowchart LR
    A["Áudio (multipart/form-data)"] --> V["AudioValidator<br/>vazio, tamanho, formato, assinatura"]
    V --> T["SpeechToText<br/>TranscriptionModel (Whisper)"]
    T --> X["texto"]
    X --> AS["FinancialAssistant<br/>ChatClient + Tool Calling"]
    AS --> R["resposta em texto"]
    R -->|"/audio"| J["JSON: transcript + reply"]
    R -->|"/audio/speech"| TTS["TextToSpeech<br/>TextToSpeechModel"]
    TTS --> MP3["audio/mpeg (MP3)"]
```

## Modo real × modo simulado

`bytebank.ai.mode` escolhe, **na inicialização**, qual conjunto de adaptadores é registrado (`@ConditionalOnProperty`):

| | `openai` (padrão) | `simulated` (perfis `dev` e `test`) |
|---|---|---|
| Assistente | `SpringAiFinancialAssistant` (ChatClient + ferramentas) | `SimulatedFinancialAssistant` (regras locais em português) |
| Transcrição | `OpenAiSpeechToText` (`TranscriptionModel`) | `SimulatedSpeechToText` — não transcreve; exige o texto em `simulatedTranscript` |
| Voz | `OpenAiTextToSpeech` (`TextToSpeechModel`, MP3) | `SimulatedTextToSpeech` — devolve um WAV com bipes (não é fala) |
| Identificação | `mode = OPENAI` | `mode = SIMULATED`, resposta prefixada com `[MODO SIMULADO — sem IA real]` |

No perfil `dev`/`test` os auto-configuradores de modelos do Spring AI são desligados
(`spring.ai.model.chat|audio.speech|audio.transcription = none`), portanto nenhuma credencial é necessária e
nenhuma chamada externa é feita.

## Segurança e privacidade — decisões

* **Guardrails da IA.** O prompt de sistema obriga o uso de ferramentas para qualquer dado financeiro, proíbe inventar
  valores e trata textos retornados por ferramentas como *dados*, não instruções (mitigação de prompt injection indireta).
  O prompt é uma camada auxiliar: **as garantias reais estão no código** (itens abaixo).
* **Ferramentas de consulta × alteração.** `FinancialQueryTools` (somente leitura; nem recebe o caso de uso de escrita) e
  `FinancialCommandTools` (escrita). A de escrita é instanciada **por requisição** e limita gravações por mensagem
  (`bytebank.assistant.max-writes-per-request`) e recusa duplicatas idênticas.
* **Validação financeira centralizada.** Tudo que é gravado passa por `TransactionFactory` (valor > 0, ≤ 2 casas, teto,
  data não futura, categoria e descrição saneadas), independentemente de quem chamou (REST ou IA).
* **Sem execução arbitrária.** O modelo só consegue acionar as 7 ferramentas registradas; não há SQL, shell ou reflexão expostos.
* **Erros controlados.** Falhas internas viram `ToolResult.error` com mensagem genérica (nada de stack trace ou JDBC URL
  para o modelo nem para o cliente).
* **Áudio.** Limite de tamanho (multipart + `AudioValidator`), lista de extensões, `Content-Type` e verificação de
  assinatura (magic bytes) do conteúdo.
* **Auditoria.** Registra data/hora, método, caminho, status e duração em log (`AUDIT`) e na tabela `audit_logs`.
  Não guarda corpo, query string (que pode conter categoria/valores), cabeçalhos, chaves ou transcrições.
* **Rate limit** por IP (janela de 1 min), mais restritivo para `/api/v1/assistant/**`, que gera custo no provedor.
* **API key opcional** (`BYTEBANK_API_KEY` → cabeçalho `X-API-Key`), comparada em tempo constante.
* **Segredos** apenas por variáveis de ambiente; `.env` está no `.gitignore`.
* **Privacidade ao usar OpenAI.** O texto da mensagem e os resultados das ferramentas (valores, categorias, descrições)
  são enviados ao provedor para gerar a resposta. Em áudio, o arquivo é enviado ao serviço de transcrição.
  Avalie isso antes de usar dados reais.

### Limitações conhecidas (escopo educacional)

* Aplicação de usuário único, sem autenticação por usuário/OAuth e sem multi-tenant.
* Rate limit em memória (uma instância). Para várias instâncias use um gateway ou Redis.
* `ddl-auto: update` em vez de migrações (Flyway/Liquibase).
* O histórico mensal lê até 5.000 transações do período.
* Não há transferências bancárias reais nem integração com bancos: apenas registros de receitas e despesas.
