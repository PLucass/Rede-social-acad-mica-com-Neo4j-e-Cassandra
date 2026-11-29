package br.edu.redesocial;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class RedeSocialService {

    public static class RegraNegocioException extends RuntimeException {
        public RegraNegocioException(String mensagem) {
            super(mensagem);
        }
    }

    public record PublicacaoComAutor(String nomeAutor, String conteudo, Instant dataHora) {}

    public record Relatorio(String nome, int totalAmigos, long totalPublicacoes,Optional<Publicacao> maisRecente) {}

    private final Neo4jDAO neo4j;
    private final CassandraDAO cassandra;

    public RedeSocialService(Neo4jDAO neo4j, CassandraDAO cassandra) {
        this.neo4j = neo4j;
        this.cassandra = cassandra;
    }

        public void cadastrarEstudante(String id, String nome, String curso) {
        exigirTexto(id, "Identificador");
        exigirTexto(nome, "Nome");
        exigirTexto(curso, "Curso");
        if (neo4j.existeEstudante(id)) {
            throw new RegraNegocioException("Ja existe um estudante com o identificador '" + id + "'.");
        }
        neo4j.criarEstudante(new Estudante(id, nome, curso));
    }

    public Estudante estabelecerAmizade(String idNovo, String idAmigo) {
        exigirTexto(idAmigo, "Identificador do amigo");
        if (idNovo.equals(idAmigo)) {
            throw new RegraNegocioException("Um estudante não pode ser amigo de si mesmo.");
        }
        Estudante amigo = neo4j.buscarEstudante(idAmigo).orElseThrow(() ->
                new RegraNegocioException("Estudante '" + idAmigo + "' nao esta cadastrado."));
        neo4j.criarAmizade(idNovo, idAmigo);
        return amigo;
    }

    public Publicacao publicar(String autorId, String conteudo) {
        exigirTexto(autorId, "Identificador do autor");
        exigirTexto(conteudo, "Conteúdo");
        exigirCadastrado(autorId);
        Publicacao p = new Publicacao(UUID.randomUUID(), autorId, conteudo.trim(),
                Instant.now().truncatedTo(ChronoUnit.MILLIS));
        cassandra.inserirPublicacao(p);
        return p;
    }

        public List<Estudante> consultarAmigos(String id) {
        exigirTexto(id, "Identificador");
        exigirCadastrado(id);
        return neo4j.listarAmigos(id);
    }

    public List<PublicacaoComAutor> publicacoesDosAmigos(String id) {
        exigirTexto(id, "Identificador");
        exigirCadastrado(id);
        List<Estudante> amigos = neo4j.listarAmigos(id);          
        List<PublicacaoComAutor> todas = new ArrayList<>();
        for (Estudante amigo : amigos) {                           
            for (Publicacao p : cassandra.listarPublicacoes(amigo.id())) {
                todas.add(new PublicacaoComAutor(amigo.nome(), p.conteudo(), p.dataHora()));
            }
        }
        // 3) Junta tudo e ordena do mais recente para o mais antigo
        todas.sort(Comparator.comparing(PublicacaoComAutor::dataHora).reversed());
        return todas;
    }

    public Relatorio relatorio(String id) {
        exigirTexto(id, "O identificador");
        Estudante e = neo4j.buscarEstudante(id).orElseThrow(() ->
                new RegraNegocioException("Estudante '" + id + "' nao esta cadastrado."));
        int amigos = neo4j.contarAmigos(id);                            
        long total = cassandra.contarPublicacoes(id);                   
        Optional<Publicacao> recente = cassandra.buscarMaisRecente(id); 
        return new Relatorio(e.nome(), amigos, total, recente);
    }

    private void exigirCadastrado(String id) {
        if (!neo4j.existeEstudante(id)) {
            throw new RegraNegocioException("Estudante '" + id + "' nao esta cadastrado.");
        }
    }

    private void exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new RegraNegocioException(campo + " nao pode ser vazio.");
        }
    }
}