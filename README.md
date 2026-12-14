# Desafio Backend                          PicPay

## Objetivo:

---

<aside>
--  
Plataforma de pagamentos simplificada, em que é possível depositar e transferir dinheiro entre usuários. Existem dois tipos de usuário: **comuns** e **lojistas**. Ambos têm carteira e podem receber transferências

</aside>

- **Repo do desafio:** https://github.com/PicPay/picpay-desafio-backend

## Regras de negócio:

---

- Cadastro com Nome Completo, CPF/CNPJ, e-mail e senha.
- CPF/CNPJ e e-mail devem ser **únicos**.
- Usuários comuns transferem para outros usuários e para lojistas.
- **Lojistas só recebem** transferências e não enviam dinheiro.
- Validar o **saldo** do pagador antes de transferir.
- Antes de finalizar, consultar o **autorizador externo** (GET): `https://util.devi.tools/api/v2/authorize`
- A transferência é uma **transação**. Em qualquer inconsistência ela é revertida e o dinheiro volta para a carteira de quem enviou.
- No recebimento, o recebedor é **notificado** por um serviço de terceiro (POST): `https://util.devi.tools/api/v1/notify`. Esse serviço pode estar indisponível ou instável.
- O serviço deve ser **RESTful**.

## Endpoint obrigatório:

---

```
POST /transfer
Content-Type: application/json

{
  "value": 100.0,
  "payer": 4,
  "payee": 15
}
```

Só o fluxo de transferência entre dois usuários é avaliado. Os demais endpoints ficam a critério do candidato. O README não define payloads de resposta nem códigos de status.

### Atenção: diferenças em relação ao vídeo

- O vídeo usa mocks criados no **Mocky** ([designer.mocky.io](http://designer.mocky.io)). O desafio atual aponta para os mocks `util.devi.tools`, listados acima.
- O vídeo usa Java, Spring Boot e MySQL. O README aceita **qualquer linguagem e framework**, e a avaliação cita PHP em vários pontos (PSR-12, PHPMD, PHPStan).

## O que será avaliado:

---

#### **Básico:**

- REST
- Git
- Capacidade analítica
- Código limpo e organizado

#### **Intermediário:**

- SOLID
- Design patterns
- Noções de cache
- Containers (Docker/Podman)
- Documentação
- Testes de unidade e integração
- Propor melhorias
- Bancos relacionais

#### **Avançado:**

- Observabilidade
- CI para testes e análise estática
- Bancos não relacionais
- Arquiteturas (CQRS, Event Sourcing, microsserviços, monólito modular)
- Mensageria
- Noções de escalabilidade
- Ferramentas de qualidade

## O que NÃO será avaliado:

---

- Fluxo de cadastro de usuários e lojistas
- Frontend
- Autenticação

## Roadmap / Lista de tarefas:

---

#### **Base do projeto:**

- [x]  Iniciar o projeto (Spring Boot, JPA, MySQL, Validator, OpenFeign).
- [ ]  Subir o MySQL via Docker e configurar a conexão.

#### **Cadastro de Wallet:**

- [ ]  Mapear as entidades `Wallet` e `WalletType`.
- [ ]  Validar a unicidade de CPF/CNPJ e e-mail.
- [ ]  Validar os dados de entrada (Hibernate Validator).

#### **Transferência (`POST /transfer`):**

- [ ]  Mapear a entidade `Transaction`.
- [ ]  Bloquear lojista como pagador.
- [ ]  Validar o saldo do pagador.
- [ ]  Consultar o autorizador externo (OpenFeign, `util.devi.tools`).
- [ ]  Realizar a transferência de forma atômica, com rollback (`@Transactional`).
- [ ]  Notificar o recebedor de forma assíncrona e tolerante a falhas (CompletableFuture, `util.devi.tools`).

#### **Qualidade e entrega:**

- [ ]  Tratar erros com Problem Details (RFC 7807) e `RestExceptionHandler`.
- [ ]  Adicionar logging com SLF4J.
- [ ]  Escrever testes unitários e de integração.
- [ ]  Dockerizar a aplicação inteira, não só o MySQL (Dockerfile e docker-compose).
- [ ]  Documentar o projeto (README com build e execução, e a API).
- [ ]  Descrever uma proposta de melhoria da arquitetura (retentativas e fila na notificação, idempotência, observabilidade).