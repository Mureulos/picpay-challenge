# PicPay Simplificado — Documento vivo

**Tipo:** Projeto · **Status:** Em desenvolvimento
**Repos:** `picpaysimplificado` · **Stack:** Java 21, Spring Boot 4.2, Spring Data JPA, MySQL 8.4, RabbitMQ 4, Docker, H2 (testes)
**Última atualização:** 16/12/2026

## 1. Resumo

API REST de uma plataforma de pagamentos simplificada, feita para o desafio backend do PicPay: usuários comuns e lojistas têm carteira, e usuários comuns transferem dinheiro entre si e para lojistas.
O fluxo de transferência está pronto: valida remetente e saldo, consulta o autorizador externo, move o saldo de forma atômica com lock pessimista e notifica os dois lados via RabbitMQ após o commit, com retentativa.
Aplicação, MySQL e RabbitMQ sobem juntos pelo docker-compose, e o fluxo tem testes de rollback, concorrência e retentativa.
Segue aberto o impasse I-01 (RabbitMQ fora do ar logo após o commit), com transactional outbox como melhoria futura.

## 2. Objetivo e escopo

**Problema:** permitir cadastro de usuários e transferências entre eles com consistência de saldo, autorização externa e notificação tolerante a falhas de um serviço instável.
**MVP:** cadastro e listagem de usuários e criação de transferências com as regras RN-01 a RN-06 garantidas.
**Fora do escopo:** fluxo completo de cadastro, frontend e autenticação (o próprio desafio não avalia).

## 3. Regras de negócio e critérios

- RN-01 — CPF/CNPJ (`document`) e e-mail são únicos; cadastro duplicado responde 409.
- RN-02 — Lojista (`MERCHANT`) só recebe; tentativa de envio responde 403.
- RN-03 — O remetente precisa ter saldo maior ou igual ao valor; senão responde 422.
- RN-04 — Antes de concluir, o autorizador externo (`GET https://util.devi.tools/api/v2/authorize`) precisa retornar `data.authorization = true`; senão responde 403.
- RN-05 — A transferência é atômica: qualquer falha reverte saldo e registro, e o dinheiro volta ao remetente.
- RN-06 — Remetente e destinatário são notificados (`POST https://util.devi.tools/api/v1/notify`); falha ou indisponibilidade da notificação não desfaz a transferência.
- CA-01 — Duas transferências concorrentes do mesmo remetente não gastam o mesmo saldo duas vezes.
- CA-02 — Notificação que falha é reenviada até o serviço responder com sucesso.

## 4. Decisões

### D-01 — Chamadas HTTP externas com RestClient

- **Alternativas descartadas:** RestTemplate — em modo de manutenção no Spring; OpenFeign — dependência extra para só duas chamadas.
- **Motivo:** API fluente e síncrona, nativa do Spring, exposta como bean em `AppConfig`.
- **Data:** 16/12/2026 · **Status:** Vigente

### D-02 — Criação de transferência atômica com `@Transactional`

- **Alternativas descartadas:** salvar transação e usuários em chamadas independentes — deixa saldo inconsistente em falha parcial.
- **Motivo:** garante RN-05 com rollback automático em qualquer exceção.
- **Data:** 16/12/2026 · **Status:** Vigente

### D-03 — Lock pessimista nos usuários, travados em ordem crescente de id

- **Alternativas descartadas:** lock otimista com `@Version` — exige retentativa no cliente ou na aplicação; sem lock — permite gasto duplo.
- **Motivo:** `PESSIMISTIC_WRITE` em `findUserByIdForUpdate` garante CA-01, e travar sempre o menor id primeiro evita deadlock entre transferências cruzadas (A→B e B→A).
- **Data:** 16/12/2026 · **Status:** Vigente

### D-04 — Notificação via RabbitMQ publicada só após o commit

- **Alternativas descartadas:** chamar o serviço de notificação dentro da transação — falha dele derrubaria a transferência; `CompletableFuture` — perde a mensagem se a aplicação cair e não tem retentativa.
- **Motivo:** `TransactionSynchronization.afterCommit` só publica quando a transferência já está gravada, evitando notificar algo que sofreu rollback; a fila desacopla a transferência da instabilidade do serviço (RN-06).
- **Data:** 16/12/2026 · **Status:** Vigente

### D-05 — Retentativa da notificação com fila de retry por TTL e dead-letter

- **Alternativas descartadas:** retry em memória no consumer — bloqueia o listener e se perde em restart.
- **Motivo:** o consumer rejeita sem requeue (`AmqpRejectAndDontRequeueException`), a mensagem vai para `notifications.retry`, espera 10 s (TTL) e volta por dead-letter para `notifications`. Garante CA-02.
- **Data:** 16/12/2026 · **Status:** Vigente

### D-06 — Exceções de domínio próprias com handler global

- **Alternativas descartadas:** `ResponseStatusException` espalhada nos services — mistura HTTP com regra de negócio.
- **Motivo:** cada regra tem sua exceção, e `ControllerExceptionHandler` (`@RestControllerAdvice`) traduz para status HTTP e `ExceptionDTO { message, status }`.
- **Data:** 16/12/2026 · **Status:** Vigente

### D-07 — Docker multi-stage e docker-compose com app, MySQL e RabbitMQ

- **Alternativas descartadas:** subir só o MySQL em container e rodar a aplicação localmente.
- **Motivo:** ambiente completo com um comando; a aplicação só sobe depois dos healthchecks do MySQL e do RabbitMQ.
- **Data:** 16/12/2026 · **Status:** Vigente

### D-08 — Testes com H2 em memória e listener do RabbitMQ desligado

- **Alternativas descartadas:** Testcontainers com MySQL e RabbitMQ reais — mais lento e exige Docker no teste.
- **Motivo:** `src/test/resources/application.properties` usa H2 (`create-drop`) e `spring.rabbitmq.listener.simple.auto-startup=false`; produtor, autorizador e serviço de notificação são mockados.
- **Data:** 16/12/2026 · **Status:** Vigente

## 5. Pontos técnicos

- PT-01 — **Arquitetura:** camadas `controller` → `services` → `repositories`, com `domain` (entidades JPA), `dtos` (records), `exceptions` e `infra` (beans do RestClient e do RabbitMQ, handler de erros).
- PT-02 — **Contrato:** `POST /users` → `{ firstName, lastName, document, balance, email, password, userType }` → 201 com o usuário criado.
- PT-03 — **Contrato:** `GET /users` → 200 com a lista de usuários.
- PT-04 — **Contrato:** `POST /transactions` → `{ value, sender, receiver }` → 200 com a transação criada.
- PT-05 — **Modelo de dados:** `users` (id, firstName, lastName, document único, email único, password, balance `BigDecimal`, userType `COMMON | MERCHANT`) e `transactions` (id, amount, sender_id, receiver_id, timestamp).
- PT-06 — **Mapa de erros:** `UserNotFoundException` 404, `MerchantTransactionException` 403, `UnauthorizedTransactionException` 403, `InsufficientBalanceException` 422, `DataIntegrityViolationException` 409, `NotificationServiceException` 503.
- PT-07 — **Mensageria:** filas duráveis `notifications` (consumida por `NotificationConsumer`) e `notifications.retry` (TTL 10 s), mensagens em JSON com `JacksonJsonMessageConverter`; payload `NotificationDTO { email, message }`.
- PT-08 — **Execução:** `docker compose up --build`; app em `8080`, MySQL em `3307` no host, RabbitMQ em `5672` e painel em `15672`.
- PT-09 — **Testes:** `TransacationServiceTest` cobre transferência com notificação após o commit, rollback ao falhar o save do destinatário, transferência não autorizada e concorrência; `NotificationConsumerTest` cobre envio e rejeição para retry.

## 6. Impasses

### I-01 — RabbitMQ fora do ar logo após o commit gera erro 500

- **Problema:** a publicação acontece no `afterCommit`; se o RabbitMQ estiver indisponível nesse instante, a transferência já foi gravada, mas a exceção sobe e o cliente recebe 500, e a notificação se perde.
- **Tentativas:** publicar após o commit (D-04) resolveu o caso de notificar transferência revertida, mas não o de broker indisponível.
- **Status:** Aberto — melhoria futura com transactional outbox (gravar o evento numa tabela na mesma transação e publicar depois por um processo separado).

## 7. Aprendizados

- AP-01 — Efeito colateral externo (mensagem, e-mail) disparado por uma transação de banco deve sair só depois do commit, senão é possível avisar sobre algo que sofreu rollback. (origem: D-04)
- AP-02 — Ao travar várias linhas com lock pessimista, trave sempre na mesma ordem (ex.: id crescente) para evitar deadlock. (origem: D-03)
- AP-03 — Publicar após o commit não é atômico com o commit; para garantia de entrega o padrão é o transactional outbox. (origem: I-01)

## 8. Em aberto

Nada registrado.

## 9. Tasks

| ID | Task | Cobre | Tamanho | Status |
|---|---|---|---|---|
| T-01 | Mapear entidades `User`, `UserType` e `Transaction` e seus repositórios | RN-01 | P | Feita |
| T-02 | Cadastro e listagem de usuários | RN-01 | P | Feita |
| T-03 | Validação da transferência (lojista e saldo) e autorizador externo com RestClient | RN-02, RN-03, RN-04 | M | Feita |
| T-04 | Exceções próprias e handler global de erros | RN-01 a RN-04 | P | Feita |
| T-05 | Rota de criação de transferências | RN-02 a RN-06 | P | Feita |
| T-06 | Transferência atômica com `@Transactional` e lock pessimista | RN-05, CA-01 | M | Feita |
| T-07 | Notificação via RabbitMQ após o commit com retentativa | RN-06, CA-02 | M | Feita |
| T-08 | Dockerfile e docker-compose com app, MySQL e RabbitMQ | — | P | Feita |
| T-09 | Testes de rollback, concorrência e retentativa | RN-05, CA-01, CA-02 | M | Feita |

## 10. Histórico

- 16/12/2026 — Documento criado a partir do código, do README e do histórico de commits — análise
