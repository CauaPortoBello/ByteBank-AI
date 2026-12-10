# ByteBank AI — Assistente Financeiro Inteligente

API REST de controle financeiro em que você registra e consulta receitas e despesas **em linguagem natural, por texto ou voz**,
construída com **Java 21, Spring Boot 3.5 e Spring AI 1.1** (ChatClient, Tool Calling, transcrição e síntese de voz).

> **Autor:** Cauã Porto Bello · **Repositório sugerido:** `bytebank-ai-spring-ai` · **Licença:** MIT

> "Registrei um gasto de 85 reais no supermercado hoje." → a IA interpreta, aciona uma ferramenta, o caso de uso valida e grava no
> PostgreSQL, e a resposta volta em texto ou em áudio. **A IA nunca inventa valores:** tudo que é financeiro vem do banco.

## Sumário

1. [Contexto: desafio DIO](#contexto-desafio-dio) · 2. [Autoria e transparência](#autoria-e-transparência) · 3. [Status de verificação](#status-de-verificação)
4. [Funcionalidades](#funcionalidades) · 5. [Tecnologias](#tecnologias) · 6. [Arquitetura](#arquitetura) · 7. [Spring AI na prática](#spring-ai-na-prática)
8. [Estrutura de diretórios](#estrutura-de-diretórios) · 9. [Como executar](#como-executar) · 10. [Variáveis de ambiente](#variáveis-de-ambiente)
11. [Configurando o provedor de IA](#configurando-o-provedor-de-ia) · 12. [Testes](#testes) · 13. [Exemplos de requisições](#exemplos-de-requisições)
14. [Segurança](#segurança) · 15. [Melhorias futuras](#melhorias-futuras) · 16. [Aprendizados técnicos](#aprendizados-técnicos)

## Contexto: desafio DIO

Este projeto é uma **evolução autoral** do desafio final do módulo **Spring AI** da trilha
[dio-spring-boot-learning-track](https://github.com/digitalinnovationone/dio-spring-boot-learning-track)
([README do módulo `05-spring-ai`](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/blob/main/05-spring-ai/README.md)).

O que foi aproveitado **do README oficial**: o fluxo (áudio → transcrição → modelo → Tool Calling → caso de uso → banco → resposta → voz),
a separação em camadas `domain` / `application` / `infrastructure` e a escolha de `ChatClient`, `TranscriptionModel` e `TextToSpeechModel`.
O pacote base `dio.budgeting` foi mantido.

O que **não** foi usado: o código-fonte do módulo da DIO (apenas o README foi consultado). Toda a implementação deste repositório é própria.
O build usa **Gradle**, como o README da DIO indica (`./gradlew`).

**Acréscimos autorais** em relação ao fluxo original: validação financeira centralizada, consultas por período/categoria/histórico mensal,
tratamento global de erros, Swagger/OpenAPI, Docker Compose, auditoria de requisições, limite de requisições, API key opcional,
validação de áudio por assinatura, **modo simulado** para rodar sem credenciais, interface web e suíte de testes.

## Autoria e transparência

Projeto idealizado e especificado por **Cauã Porto Bello**. A implementação inicial deste código-fonte foi **gerada com a assistência do
Claude (Anthropic)** a partir dessa especificação, incluindo testes e documentação. Cabe ao autor revisar, executar o build, ajustar e
publicar. Este README não afirma nenhuma atividade de aprendizagem além do que o repositório de fato contém.


## Status de verificação

Esta seção apresenta o estado das verificações realizadas localmente em 10/12/2026, utilizando Java 21 e Gradle 8.14.3.

| Item | Situação |
|---|---|
| Compilação completa do projeto com Java 21 | ✅ aprovada |
| `.\gradlew.bat build` / `bootJar` | ✅ **BUILD SUCCESSFUL** — 7 tarefas executadas |
| Testes automatizados registrados nos relatórios Gradle | ✅ **111 testes, 0 falhas, 0 erros e 0 ignorados** |
| Testes unitários (JUnit 5, Mockito e AssertJ) | ✅ aprovados |
| Testes de integração (`@SpringBootTest`, API, segurança e persistência) | ✅ aprovados nos relatórios apresentados |
| Camadas Spring Boot, Spring Data JPA e Spring AI | ✅ compilação completa confirmada pelo build local |
| Integrações reais com OpenAI (chat, Whisper e TTS) | ⚠️ não verificadas com chamadas reais |
| `externalTest` | ⚠️ não executado |
| Docker / Docker Compose | ⚠️ não verificados independentemente |

**Verificação local:** o build completo foi executado com sucesso em ambiente Windows, utilizando Java 21 e Gradle 8.14.3.

**Testes automatizados:** os relatórios XML do Gradle registram 111 testes distribuídos em 15 classes, todos sem falhas, erros ou testes ignorados. O comando `.\gradlew.bat test` retornou `UP-TO-DATE`, indicando que o Gradle reutilizou os resultados existentes, em vez de executar novamente as tarefas.

**Observação:** os 85 testes unitários executados originalmente durante a geração com stubs mínimos não devem ser somados aos 111 testes registrados nos relatórios locais.

As integrações reais com a OpenAI e a validação independente do ambiente Docker permanecem pendentes.


## Funcionalidades

* **Transações:** cadastro de receitas e despesas, consulta por ID, listagem paginada, filtros por tipo/categoria/período, histórico.
* **Saldos e resumos:** saldo, soma de receitas e despesas, totais por categoria, resumo e histórico mensal.
* **Assistente por texto:** `ChatClient` + **Tool Calling** com 7 ferramentas (5 de consulta e 2 de escrita, em classes separadas).
* **Voz:** áudio → transcrição (Whisper) → assistente → resposta em texto ou **MP3** (TTS).
* **Validação financeira centralizada** (`TransactionFactory`): `BigDecimal`, valor > 0, ≤ 2 casas, teto, data válida/não futura.
* **Erros padronizados** (`ApiError`), **Swagger UI**, **auditoria**, **rate limit**, **API key opcional**, **modo simulado**, **interface web**.

## Tecnologias

Java 21 · Spring Boot 3.5.15 · Spring AI 1.1.8 (starter OpenAI) · Spring Web / Data JPA / Validation / Actuator · PostgreSQL 16 ·
H2 (dev e testes) · springdoc-openapi 2.8.9 · JUnit 5 · Mockito · AssertJ · Gradle (wrapper 8.14.3) · Docker / Compose.

> Spring AI 1.1.x é a linha compatível com Spring Boot 3.5. O Spring AI 2.x exige Spring Boot 4 (caminho de migração futuro).

## Arquitetura

```mermaid
flowchart LR
    UI["Web UI / curl / Swagger"] --> CTRL["Controllers REST"]
    CTRL --> UC["Casos de uso"]
    CTRL --> SVC["AssistantCommandService"]
    SVC --> AST["FinancialAssistant"]
    AST -->|ChatClient| LLM["Modelo (OpenAI)"]
    LLM -->|tool call| TOOLS["Ferramentas @Tool"]
    TOOLS --> UC
    UC --> REPO["TransactionRepository (contrato)"]
    REPO --> JPA["Adaptador JPA"] --> DB[("PostgreSQL")]
```

Regras: o **domínio** não conhece Spring nem Spring AI; os **casos de uso** servem REST e IA; a IA **não acessa o banco**; controllers não têm
regra de negócio. Detalhes e diagramas de sequência em [`docs/arquitetura.md`](docs/arquitetura.md).

## Spring AI na prática

**Spring AI** é um framework que dá uma API portável (independente de fornecedor) para modelos de IA no ecossistema Spring.
Aqui são usados quatro recursos:

* **`ChatClient`** — API fluente para conversar com o modelo. Em `SpringAiFinancialAssistant`:

  ```java
  chatClient.prompt()
      .system(s -> s.text(SystemPrompts.FINANCIAL_ASSISTANT).param("today", today).param("timezone", tz))
      .user(u -> u.text("{pergunta}").param("pergunta", message))
      .tools(queryTools, commandTools)   // ferramentas disponíveis só nesta chamada
      .call()
      .content();
  ```

* **Tool Calling** — métodos Java anotados com `@Tool` são descritos ao modelo (nome, descrição e parâmetros em JSON Schema).
  Quando o modelo decide que precisa de um dado ou ação, ele devolve um *pedido de ferramenta*; o Spring AI executa o método, envia o
  resultado de volta ao modelo e repete até haver uma resposta final. Aqui cada `@Tool` apenas chama um **caso de uso**:

  | Ferramenta | Classe | Tipo |
  |---|---|---|
  | `register_income`, `register_expense` | `FinancialCommandTools` | escrita (instância por requisição, com limite de gravações) |
  | `get_balance`, `get_expenses`, `get_income`, `list_recent_transactions`, `get_financial_summary` | `FinancialQueryTools` | somente leitura |

  Períodos como "este mês" são resolvidos **pela aplicação** (`period=THIS_MONTH`), não pela IA — modelos erram contas de calendário.

* **`TranscriptionModel`** — converte o áudio em texto (`whisper-1`, idioma `pt`).
* **`TextToSpeechModel`** — converte a resposta em voz (MP3).

### Fluxo de transcrição

`multipart (file)` → `AudioValidator` (vazio, tamanho, extensão, `Content-Type`, assinatura) → `TranscriptionModel` → texto →
`ChatClient` + ferramentas → resposta. Falhas do provedor viram `502 TRANSCRIPTION_ERROR`.

### Fluxo de geração de voz

Resposta final (até 4.000 caracteres) → `TextToSpeechModel.call(texto)` → `byte[]` MP3 → resposta `audio/mpeg` com os cabeçalhos
`X-AI-Mode`, `X-Reply-Text` e `X-Transcript`.

```mermaid
sequenceDiagram
    actor U as Usuário
    participant API as /assistant/audio/speech
    participant STT as TranscriptionModel
    participant AI as ChatClient + Tools
    participant DB as PostgreSQL
    participant TTS as TextToSpeechModel
    U->>API: áudio (multipart)
    API->>STT: bytes do áudio
    STT-->>API: "Gastei 50 reais com alimentação"
    API->>AI: texto
    AI->>DB: register_expense → caso de uso → INSERT
    AI-->>API: "Despesa de R$ 50,00 registrada."
    API->>TTS: texto da resposta
    TTS-->>API: MP3
    API-->>U: audio/mpeg
```

## Estrutura de diretórios

```
bytebank-ai/
├── build.gradle · settings.gradle · gradlew · gradle/wrapper/
├── Dockerfile · docker-compose.yml · .env.example · .gitignore · LICENSE
├── .github/workflows/ci.yml
├── docs/ (arquitetura.md · endpoints.md · exemplos.md)
└── src/
    ├── main/java/dio/budgeting/
    │   ├── ByteBankAiApplication.java
    │   ├── domain/ (model · repository · service · exception)
    │   ├── application/ (usecase · service · port · exception)
    │   └── infrastructure/
    │       ├── http/ (controller · dto · advice · filter)
    │       ├── persistence/ (entity · repository · adapter)
    │       ├── ai/ (assistant · tools · transcription · speech · config)
    │       └── config/
    ├── main/resources/ (application.yml · application-dev.yml · application-test.yml · static/index.html)
    └── test/java/dio/budgeting/ (domain · application · infrastructure · support)
```

## Como executar

**Pré-requisitos:** JDK 21 · (opcional) Docker + Docker Compose · (para IA real) chave de API da OpenAI.

### A) Sem credenciais e sem Docker (modo simulado, banco H2 em memória)

```bash
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun          # Windows PowerShell: $env:SPRING_PROFILES_ACTIVE="dev"; .\gradlew.bat bootRun
```

Abra <http://localhost:8080> (interface) ou <http://localhost:8080/swagger-ui.html>. O selo **MODO SIMULADO** aparece na tela e toda resposta
do assistente é prefixada com `[MODO SIMULADO — sem IA real]`. Nenhuma IA real é executada.

### B) Localmente com PostgreSQL e IA real

```bash
docker compose up -d db                 # sobe só o PostgreSQL (porta 5432)
export OPENAI_API_KEY=sk-...            # NUNCA versione a chave
./gradlew bootRun
```

Na IDE (IntelliJ/Eclipse): importe como projeto Gradle e defina as variáveis de ambiente na configuração de execução
(a aplicação **não** lê o arquivo `.env` sozinha; o Docker Compose lê).

### C) Tudo com Docker

```bash
cp .env.example .env                    # edite OPENAI_API_KEY e a senha do banco
docker compose up --build
```

Para subir no Docker **sem chave de IA**, defina no `.env`: `BYTEBANK_AI_MODE=simulated` e `SPRING_PROFILES_ACTIVE=dev`
(o banco continua sendo o PostgreSQL do Compose). Sem isso, o modo padrão é `openai` e a aplicação exige `OPENAI_API_KEY`.

## Variáveis de ambiente

| Variável | Padrão | Descrição |
|---|---|---|
| `OPENAI_API_KEY` | — | Chave da OpenAI (obrigatória no modo `openai`) |
| `OPENAI_CHAT_MODEL` | `gpt-4o-mini` | Modelo de chat com suporte a ferramentas |
| `OPENAI_TRANSCRIPTION_MODEL` | `whisper-1` | Modelo de transcrição |
| `OPENAI_SPEECH_MODEL` / `OPENAI_SPEECH_VOICE` | `gpt-4o-mini-tts` / `alloy` | Modelo e voz do TTS |
| `BYTEBANK_AI_MODE` | `openai` | `openai` ou `simulated` |
| `SPRING_PROFILES_ACTIVE` | — | `dev` (simulado + H2), `test` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/bytebank` / `bytebank` / `bytebank` | Banco |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `bytebank` | Usadas pelo Docker Compose |
| `BYTEBANK_API_KEY` | vazio | Se definida, exige `X-API-Key` em `/api/**` |
| `AUDIO_MAX_FILE_SIZE` | `5MB` | Tamanho máximo do áudio |
| `RATE_LIMIT_PER_MINUTE` / `RATE_LIMIT_AI_PER_MINUTE` | `120` / `20` | Limites por IP/minuto |
| `JPA_DDL_AUTO` | `update` | Estratégia do Hibernate |

## Configurando o provedor de IA

1. Crie uma chave em <https://platform.openai.com/api-keys> e configure faturamento/créditos na conta.
2. Exporte `OPENAI_API_KEY` (ou defina no `.env` para o Compose).
3. O modelo de chat precisa suportar *tool calling*. Para trocar de modelo, use `OPENAI_CHAT_MODEL`.
   Alguns modelos mais novos só aceitam a temperatura padrão: se receber erro de parâmetro, remova `temperature` de `spring.ai.openai.chat.options`.
4. Outros provedores: troque o starter (`spring-ai-starter-model-*`) e adapte as propriedades; as portas `FinancialAssistant`,
   `SpeechToText` e `TextToSpeech` isolam o restante da aplicação.
5. **Privacidade:** no modo `openai`, mensagens, resultados das ferramentas (valores, categorias, descrições) e áudios são enviados ao provedor.

## Testes

```bash
./gradlew test               # unitários + integração (H2 + IA simulada). Nunca chama provedor externo.
./gradlew unitTest           # só unitários (sem contexto Spring)
./gradlew integrationTest    # só integração
OPENAI_API_KEY=sk-... ./gradlew externalTest   # chama a OpenAI de verdade (custa tokens); opcional
```

| Tipo | O que cobre |
|---|---|
| Unitários (domínio) | validação financeira, categoria, intervalo de datas, tipos, ids |
| Unitários (aplicação) | cadastro de receita/despesa (Mockito), saldo, categoria, período, resumo, histórico, paginação, validação de áudio, orquestração texto/voz |
| Unitários (IA) | **Tool Calling** com dependências simuladas, limites de escrita, erros controlados, separação leitura/escrita, assistente e voz simulados |
| Integração (`integration`) | persistência JPA, controllers ponta a ponta, formato de erros, áudio (vazio/formato/conteúdo/tamanho), auditoria, API key, rate limit, Swagger |
| Externos (`external`) | Tool Calling e TTS reais com a OpenAI — **só com `OPENAI_API_KEY`** |

## Exemplos de requisições

```bash
curl -s -X POST http://localhost:8080/api/v1/transactions -H "Content-Type: application/json" \
  -d '{"description":"Compras no supermercado","amount":85.50,"type":"DESPESA","category":"Alimentação"}'

curl -s -X POST http://localhost:8080/api/v1/assistant/chat -H "Content-Type: application/json" \
  -d '{"message":"Quanto gastei este mês?"}'

curl -s -X POST http://localhost:8080/api/v1/assistant/audio/speech -F "file=@comando.mp3" -o resposta.mp3
```

Resposta do chat no modo simulado (saída real do assistente simulado):

```json
{ "reply": "[MODO SIMULADO — sem IA real] Você gastou R$ 165,00 neste mês. Por categoria: Supermercado R$ 85,00, Alimentação R$ 50,00, Transporte R$ 30,00.",
  "mode": "SIMULATED", "simulated": true }
```

Mais exemplos (REST, texto, voz, erros) em [`docs/exemplos.md`](docs/exemplos.md); contrato completo em [`docs/endpoints.md`](docs/endpoints.md).

## Segurança

Validação de entrada (Bean Validation + domínio) · limite e verificação de arquivos de áudio · rate limit · API key opcional ·
erros sem detalhes internos · segredos só em variáveis de ambiente · ferramentas de consulta separadas das de alteração com limites por requisição ·
IA restrita às ferramentas autorizadas · auditoria sem dados financeiros. Detalhes e limitações em [`docs/arquitetura.md`](docs/arquitetura.md).
**Projeto educacional:** não realiza transferências bancárias reais e não tem autenticação por usuário — não o exponha publicamente com dados reais sem essa camada.

## Melhorias futuras

Autenticação (Spring Security + JWT) e multiusuário · migrações com Flyway · orçamento por categoria e alertas · exportação CSV/OFX ·
streaming de respostas (`StreamingTextToSpeechModel`, SSE) · cache e rate limit distribuído (Redis) · observabilidade (Micrometer/OpenTelemetry) ·
avaliação automática de prompts · migração para Spring Boot 4 / Spring AI 2.x.

## Aprendizados técnicos

O que este projeto demonstra na prática: Arquitetura em camadas com núcleo livre de framework · Tool Calling com ferramentas
de leitura e escrita separadas e limites por requisição · mitigação de alucinação financeira (a IA só enxerga dados via ferramentas) ·
validação centralizada de regras · fluxo de voz de ponta a ponta · estratégia de testes que não depende de provedor externo
(portas + modo simulado + mocks) · cuidados de segurança em APIs que expõem IA.

## Licença

[MIT](LICENSE) © 2026 Cauã Porto Bello
