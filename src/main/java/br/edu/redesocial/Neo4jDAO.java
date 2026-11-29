package br.edu.redesocial;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Neo4jDAO implements AutoCloseable {

    //conexao com o banco
    private final Driver driver;

    public Neo4jDAO(String uri, String usuario, String senha) {
        this.driver = GraphDatabase.driver(uri, AuthTokens.basic(usuario, senha));
        this.driver.verifyConnectivity(); // falha logo se o banco estiver fora do ar
    }

    @Override
    public void close() {
        driver.close();
    }

    public void prepararEsquema() {
        try (Session session = driver.session()) {
            session.run("CREATE CONSTRAINT estudante_id_unico IF NOT EXISTS "
                    + "FOR (e:Estudante) REQUIRE e.id IS UNIQUE").consume();
        }
    }

    public boolean existeEstudante(String id) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> tx.run(
                    "MATCH (e:Estudante {id: $id}) RETURN count(e) > 0 AS existe",
                    Map.of("id", id)).single().get("existe").asBoolean());
        }
    }

        public void criarEstudante(Estudante estudante) {
        try (Session session = driver.session()) {
            session.executeWrite(tx -> tx.run(
                    "CREATE (e:Estudante {id: $id, nome: $nome, curso: $curso})",
                    Map.of("id", estudante.id(), "nome", estudante.nome(), "curso", estudante.curso())
            ).consume());
        }
    }

    public Optional<Estudante> buscarEstudante(String id) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                List<Record> registros = tx.run(
                        "MATCH (e:Estudante {id: $id}) RETURN e.id AS id, e.nome AS nome, e.curso AS curso",
                        Map.of("id", id)).list();
                if (registros.isEmpty()) {
                    return Optional.<Estudante>empty();
                }
                Record r = registros.get(0);
                return Optional.of(new Estudante(r.get("id").asString(),
                        r.get("nome").asString(), r.get("curso").asString()));
            });
        }
    }

    public void criarAmizade(String idA, String idB) {
        try (Session session = driver.session()) {
            session.executeWrite(tx -> tx.run(
                    "MATCH (a:Estudante {id: $a}), (b:Estudante {id: $b}) "
                    + "MERGE (a)-[:AMIGO_DE]-(b)",
                    Map.of("a", idA, "b", idB)).consume()
                );
        }
    }

    public List<Estudante> listarAmigos(String id) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> tx.run(
                    "MATCH (:Estudante {id: $id})-[:AMIGO_DE]-(amigo:Estudante) "
                    + "RETURN DISTINCT amigo.id AS id, amigo.nome AS nome, amigo.curso AS curso "
                    + "ORDER BY nome",
                    Map.of("id", id)).list(r -> new Estudante(
                    r.get("id").asString(), r.get("nome").asString(), r.get("curso").asString()
                    )
                )
            );
        }
    }

    public int contarAmigos(String id) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> tx.run(
                    "MATCH (:Estudante {id: $id})-[:AMIGO_DE]-(amigo:Estudante) "
                    + "RETURN count(DISTINCT amigo) AS total",
                    Map.of("id", id)).single().get("total").asInt()
                );
        }
    }
}
