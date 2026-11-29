# Rede Social Acadêmica — Java, Neo4j e Cassandra

Aplicação de console em Java (sem frameworks) que implementa uma rede social acadêmica. Os dados são divididos entre dois bancos NoSQL:

| Banco | O que armazena | Linguagem | Driver oficial para Java |
|-------|----------------|-----------|--------------------------|
| **Neo4j** (grafo) | estudantes (`:Estudante`) e amizades (`:AMIGO_DE`) | Cypher | `org.neo4j.driver:neo4j-java-driver` |
| **Apache Cassandra** (colunas) | publicações dos estudantes | CQL | `com.datastax.oss:java-driver-core` |

## 1. Requisitos de software

- JDK 17 ou superior (compilação e execução)
- Apache Maven 3.6 ou superior
- Docker e Docker Compose (para executar o Neo4j e o Cassandra)
- Acesso à internet na primeira execução, para o Maven baixar as dependências


## 2. Configuração de conexão

Os valores padrão já correspondem ao `docker-compose.yml`. Para alterá-los, defina variáveis de ambiente antes de executar:

| Variável | Valor padrão |
|----------|--------------|
| `NEO4J_URI` | `bolt://localhost:7687` |
| `NEO4J_USER` | `neo4j` |
| `NEO4J_PASSWORD` | `senha12345` |
| `CASSANDRA_HOST` | `localhost` |
| `CASSANDRA_PORT` | `9042` |
| `CASSANDRA_DC` | `datacenter1` |
| `CASSANDRA_KEYSPACE` | `rede_social` |

A senha `senha12345` é apenas usada para desenvolvimento local definida no `docker-compose.yml`; nenhuma credencial pessoal é usada.

## 3. Inicialização dos bancos de dados

Na pasta do projeto (onde está o `docker-compose.yml`):

```bash
docker compose up -d
```

Aguardar de 1 a 2 minutos, pois o Cassandra demora para ficar pronto. Para verificar:

```bash
docker exec rede-cassandra cqlsh -e "DESCRIBE KEYSPACES"
```

Se listar os keyspaces sem erro, o Cassandra está pronto. O Neo4j fica disponível em `http://localhost:7474` (usuário `neo4j`, senha `senha12345`).

## 4. Criação das estruturas de dados

A aplicação cria as estruturas automaticamente ao iniciar (todos os comandos usam `IF NOT EXISTS`), então não é preciso executar nenhum script de preparação:

- **Cassandra:** keyspace `rede_social` e tabela `publicacoes_por_estudante` (ver seção 8).
- **Neo4j:** restrição de unicidade do `id` em `(:Estudante)`.

Opcionalmente, o arquivo `scripts/dados_exemplo.cypher` carrega estudantes e amizades de exemplo no Neo4j:

```bash
docker exec -i rede-neo4j cypher-shell -u neo4j -p senha12345 < scripts/dados_exemplo.cypher
```

## 5. Compilação e execução

```bash
mvn clean compile
mvn -q compile exec:java
```

Para encerrar a aplicação, escolha a opção `0` do menu. Para parar os bancos mantendo os dados: `docker compose stop`. Para apagar tudo e recomeçar: `docker compose down -v`.

## 6. Funcionalidades

Menu da aplicação:

```
===== REDE SOCIAL ACADEMICA =====

1. Cadastrar estudante e estabelecer amizade
2. Publicar mensagem
3. Consultar amigos
4. Visualizar publicacoes dos amigos
5. Consultar relatorio de atividade da rede
0. Encerrar aplicacao
```

Observação: o primeiro estudante da rede ainda não tem com quem fazer amizade. Por isso, na funcionalidade 1, o identificador do amigo pode ser deixado em branco para cadastrar apenas o estudante.

## 7. Exemplos de utilização

### 7.1 Cadastrar estudante e estabelecer amizade

Informa-se identificador, nome e curso. O estudante é gravado no Neo4j e, em seguida, informa-se o identificador de um estudante já cadastrado para criar a amizade (`AMIGO_DE`).

![Cadastro de estudante](img/cadastro-id.png)

Cadastro de um estudante com a amizade criada com outro já existente:

![Cadastro com criação de amizade](img/criar-id-e-amizade.png)

Tentativa de cadastrar um identificador que já existe, que é recusada pelo sistema:

![Cadastro com identificador já existente](img/cadastro-id-existente.png)

### 7.2 Publicar mensagem

Informa-se o autor (que precisa estar cadastrado no Neo4j) e o conteúdo. O sistema gera o identificador da publicação e a data e hora, e grava no Cassandra.

![Publicar mensagem](img/publicar-mensagem.png)

### 7.3 Consultar amigos

Lista identificador, nome e curso dos amigos do estudante, consultando o Neo4j com Cypher. Quando o estudante não tem amigos, o sistema informa isso:

![Consultar amigos de estudante sem amigos](img/consultar-amigos-sem-amigos.png)

### 7.4 Visualizar publicações dos amigos

O Neo4j identifica os amigos e o Cassandra fornece as publicações de cada um. O resultado é apresentado da mais recente para a mais antiga, com nome do autor, conteúdo e data e hora.

![Visualizar publicações dos amigos](img/visualizar-publicacoes-amigos.png)

### 7.5 Consultar relatório de atividade da rede

Combina os dois bancos: nome do estudante e quantidade de amigos (Neo4j) com quantidade de publicações e publicação mais recente (Cassandra).

![Relatório de atividade](img/consultar-relatorio.png)

## 8. Modelo de dados

### Neo4j

- Nó `(:Estudante {id, nome, curso})`, com restrição de unicidade em `id`.
- Amizade: `(a)-[:AMIGO_DE]-(b)`. O `MERGE` sem direção cria uma única relação por par de estudantes, e as consultas ignoram a direção, o que torna a amizade mútua e sem duplicação.

### Cassandra

Tabela `rede_social.publicacoes_por_estudante`:

```sql
PRIMARY KEY ((estudante_id), data_hora, publicacao_id)
WITH CLUSTERING ORDER BY (data_hora DESC, publicacao_id DESC)
```

- `estudante_id` é a chave de partição: todas as publicações de um autor ficam juntas e toda consulta filtra por ela, sem varredura da tabela.
- `data_hora` e `publicacao_id` são colunas de clustering: as linhas já são gravadas da mais recente para a mais antiga, e o `publicacao_id` (UUID) garante a unicidade.

## 9. Estrutura do projeto

```
pom.xml                           dependências e plugins do Maven
docker-compose.yml                Neo4j e Cassandra
README.md
img/                              capturas de tela dos testes
scripts/
  dados_exemplo.cypher            dados de exemplo (opcional)
src/main/java/br/edu/redesocial/
  Main.java                       menu de console
  RedeSocialService.java          regras de negócio e integração dos dois bancos
  Neo4jDAO.java                   Cypher e driver do Neo4j
  CassandraDAO.java               CQL e driver do Cassandra
  Estudante.java                  registro do estudante
  Publicacao.java                 registro da publicação
  Config.java                     parâmetros de conexão
```

## 10. Tratamento de erros

- Identificador, nome, curso ou conteúdo vazios.
- Identificador de estudante duplicado e amizade de um estudante consigo mesmo.
- Amigo ou autor não cadastrado.
- Estudantes sem amigos ou sem publicações (mensagens específicas e contagem zero no relatório).
- Falhas de conexão com os bancos: a aplicação informa o erro e orienta a verificar se os contêineres estão ativos.
- As conexões e sessões dos drivers são encerradas ao sair da aplicação (`try-with-resources`).
