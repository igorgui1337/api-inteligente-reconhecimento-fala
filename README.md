# API Inteligente com Reconhecimento de Fala e Spring Boot

Projeto final da trilha **Itaú - Java com Inteligência Artificial** (DIO):
uma API de orçamento pessoal que entende comandos de voz em português,
registra e consulta transações financeiras de verdade e responde em texto
ou em áudio.

## O que o projeto faz

Fluxo principal:

1. O cliente envia um arquivo de áudio com um comando, por exemplo:
   *"registra uma despesa de 150 reais no mercado"*.
2. O áudio é transcrito para texto (Speech-to-Text) com a `TranscriptionModel`
   do Spring AI.
3. O `ChatClient` interpreta a intenção e, via **Tool Calling**, chama as
   funções reais da aplicação (`@Tool`) para criar ou consultar transações.
   O modelo nunca acessa o banco diretamente: ele pede, a aplicação executa.
4. A resposta final pode voltar em texto (JSON, junto da transcrição) ou
   convertida em áudio MP3 (Text-to-Speech) com a `TextToSpeechModel`.

Além do assistente, a API expõe endpoints REST clássicos de transações,
usando as mesmas regras de negócio que as ferramentas da IA chamam.

## Evolução própria implementada

Sobre a base do desafio, implementei:

- **Resumo mensal financeiro** (`GET /transactions/summary?month=AAAA-MM` e
  ferramenta `monthlySummary` para a IA): total de receitas, total de
  despesas, **saldo do mês** e **despesas agrupadas por categoria**. Assim o
  assistente responde *"quanto gastei com alimentação este mês?"* com números
  calculados pela aplicação, e não estimados pelo modelo.
- **Validações antes de salvar**: descrição obrigatória, valor maior que zero,
  tipo obrigatório e categoria normalizada (sem espaços e em minúsculas),
  valendo tanto para o endpoint REST quanto para o comando de voz.
- **Testes automatizados** das regras de negócio (validações e resumo mensal)
  e do contexto da aplicação, executados no GitHub Actions a cada push.

## Tecnologias usadas

- Java 17+ (build validado com JDK 21 no GitHub Actions)
- Spring Boot 4.2 (Web, Data JPA, Validation)
- Spring AI 2.1 (`ChatClient`, `TranscriptionModel`, `TextToSpeechModel`,
  Tool Calling com `@Tool`)
- OpenAI como provedor dos modelos de chat, transcrição e voz
- H2 em memória (padrão) e PostgreSQL via Docker Compose (perfil `postgres`)
- Maven e GitHub Actions (build e testes)

## Como executar

Pré-requisito: uma chave da OpenAI na variável de ambiente (a chave nunca
fica no código):

```bash
export OPENAI_API_KEY=sua-chave-aqui
mvn spring-boot:run
```

Para usar PostgreSQL em vez do H2:

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Como testar o fluxo principal

Registrar uma transação pelo REST:

```bash
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description":"mercado","amount":150.90,"type":"DESPESA","category":"alimentação"}'
```

Consultar o resumo do mês:

```bash
curl "http://localhost:8080/transactions/summary?month=2026-12"
```

Comando em texto para o assistente (mesmo caminho do comando de voz,
sem a transcrição):

```bash
curl -X POST http://localhost:8080/assistant/text \
  -H "Content-Type: application/json" \
  -d '{"message":"registra uma despesa de 80 reais com transporte"}'
```

Comando de voz (áudio entra, transcrição e resposta saem):

```bash
curl -X POST http://localhost:8080/assistant/voice \
  -F "audio=@comando.mp3"
```

Comando de voz com resposta falada em MP3:

```bash
curl -X POST http://localhost:8080/assistant/voice/audio \
  -F "audio=@comando.mp3" -o resposta.mp3
```

Rodar os testes:

```bash
mvn test
```

## O que aprendi

- Como o Spring AI abstrai provedores de IA atrás de interfaces
  (`TranscriptionModel`, `TextToSpeechModel`, `ChatClient`), permitindo
  trocar o provedor por configuração, sem mudar o código da aplicação.
- Que Tool Calling é a ponte segura entre IA e regra de negócio: o modelo
  decide *o que* chamar, mas quem valida, persiste e calcula é a aplicação.
- A importância de não deixar a IA "chutar" números: consultas financeiras
  precisam ser calculadas por código determinístico (como o resumo mensal)
  e apenas *apresentadas* pelo modelo.
- Como fechar o ciclo de voz completo (áudio → texto → ação → texto → áudio)
  mantendo a arquitetura em camadas: controller fino, serviço com a regra e
  ferramentas da IA reutilizando o mesmo serviço do REST.
