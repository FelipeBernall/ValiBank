# ValiBank

## Sobre o projeto

O ValiBank é um projeto pessoal de desenvolvimento back-end que simula operações de um sistema bancário.

O projeto foi criado para aplicar conhecimentos em Java e Spring Boot no contexto de aplicações financeiras, explorando regras de negócio, consistência de dados, controle de concorrência, testes automatizados e integração contínua.

Seu desenvolvimento é incremental, com planejamento de tarefas no Jira, versionamento com Git e utilização de branches e Pull Requests.

## Funcionalidades

- Cadastro de clientes com validação de dados.
- Abertura de contas bancárias.
- Consulta de contas e saldo.
- Depósitos e saques.
- Transferências entre contas.
- Consulta de extrato bancário.
- Controle de concorrência de saldo.
- Rastreabilidade de transferências.
- Tratamento centralizado de exceções.

## Tecnologias utilizadas

| Tecnologia | Finalidade |
|---|---|
| Java 21 | Linguagem de programação |
| Spring Boot | Desenvolvimento da aplicação |
| Spring Web MVC | API REST |
| Spring Data JPA / Hibernate | Persistência de dados |
| PostgreSQL | Banco de dados relacional |
| Flyway | Versionamento do banco de dados |
| Bean Validation | Validação de dados |
| MapStruct | Mapeamento de objetos |
| Lombok | Redução de código repetitivo |
| Swagger / OpenAPI | Documentação da API |
| JUnit / Mockito | Testes unitários |
| MockMvc / Testcontainers | Testes de integração |
| Docker Compose | Infraestrutura local |
| Maven | Gerenciamento de dependências |
| GitHub Actions | Integração contínua |

## Arquitetura

O projeto utiliza uma arquitetura em camadas organizada por funcionalidade (Package by Feature).

Cada funcionalidade possui seus próprios componentes, evitando a concentração de todas as classes em pacotes globais de controllers, services e repositories.

```text
src/main/java/com/felipe/valibank/
├── cliente/
├── conta/
├── movimentacao/
├── transferencia/
├── exception/
└── ValiBankApplication.java
```

Exemplo da organização interna de uma funcionalidade:

```text
cliente/
├── controller/
├── documentation/
├── dto/
│   ├── request/
│   └── response/
├── entity/
├── exception/
├── mapper/
├── repository/
└── service/
```

## Diferenciais técnicos

### Controle de concorrência

As operações que alteram o saldo utilizam bloqueio pessimista (`PESSIMISTIC_WRITE`) para evitar conflitos durante atualizações concorrentes de uma mesma conta.

### Consistência das operações financeiras

Depósitos, saques e transferências são executados dentro de transações, utilizando `@Transactional`.

Os valores monetários são representados com `BigDecimal`, evitando problemas de precisão associados a tipos de ponto flutuante.

### Rastreabilidade de transferências

Cada transferência possui um identificador UUID compartilhado entre as movimentações de débito e crédito, permitindo relacionar os registros da operação.

### Tratamento de exceções

A aplicação possui tratamento centralizado de exceções, com padronização das respostas de erro da API.

### Versionamento do banco de dados

O schema do PostgreSQL é gerenciado por migrations com Flyway. O Hibernate é configurado para validar a estrutura do banco, sem realizar alterações automáticas.

## Endpoints

| Método | Endpoint | Descrição |
|---|---|---|
| POST | `/api/clientes` | Cadastrar cliente |
| POST | `/api/contas` | Abrir conta |
| GET | `/api/contas/{id}` | Consultar conta e saldo |
| POST | `/api/contas/{id}/depositos` | Realizar depósito |
| POST | `/api/contas/{id}/saques` | Realizar saque |
| GET | `/api/contas/{contaId}/extrato` | Consultar extrato |
| POST | `/api/transferencias` | Realizar transferência |

## Como executar

### Pré-requisitos

- Java 21
- Docker
- Docker Compose
- Git

O projeto utiliza Maven Wrapper, não sendo necessária a instalação manual do Maven.

### 1. Clonar o repositório

```bash
git clone https://github.com/FelipeBernall/ValiBank.git
cd ValiBank
```

### 2. Configurar as variáveis de ambiente

```bash
cp .env.example .env
```

Preencha o arquivo `.env` com as configurações do ambiente local:

| Variável | Descrição |
|---|---|
| DB_NAME | Nome do banco de dados |
| DB_USERNAME | Usuário do PostgreSQL |
| DB_PASSWORD | Senha do PostgreSQL |
| DB_PORT | Porta local do banco |
| DB_HOST | Host do banco de dados |

Utilize `localhost` como host e uma porta disponível em sua máquina.

O arquivo `.env` não deve ser versionado.

### 3. Iniciar o banco de dados

```bash
docker compose up -d
```

### 4. Carregar as variáveis de ambiente

No Linux ou macOS, utilizando um arquivo `.env` compatível com shell:

```bash
set -a
source .env
set +a
```

### 5. Executar a aplicação

```bash
./mvnw spring-boot:run
```

A API estará disponível em:

http://localhost:8080

## Documentação da API

A documentação dos endpoints pode ser acessada através do Swagger UI:

http://localhost:8080/swagger-ui/index.html

## Testes automatizados

O projeto possui testes unitários e de integração para validar regras de negócio, endpoints e operações de persistência.

Os testes de integração utilizam PostgreSQL através do Testcontainers.

Para executar os testes, mantenha o Docker em execução e utilize:

```bash
./mvnw clean verify
```

## Integração contínua

O projeto utiliza GitHub Actions para executar a compilação e os testes automatizados em pushes para a branch main e Pull Requests destinados a ela.

## Status do projeto

O MVP bancário está implementado. O projeto continua em desenvolvimento e recebe novas funcionalidades conforme a necessidade.

### Próximas implementações

- [ ] Autenticação com Spring Security e JWT.
- [ ] Autorização das operações pelo titular da conta.
- [ ] Idempotência em operações financeiras.
- [ ] Observabilidade da aplicação.
- [ ] Deploy em ambiente de nuvem.

As funcionalidades atuais ainda não possuem autenticação e autorização. O projeto possui finalidade educacional e não deve ser utilizado para operações financeiras reais.

## Autor

**Felipe Bernal**

[GitHub](https://github.com/FelipeBernall)