package br.edu.redesocial;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class CassandraDAO implements AutoCloseable {

    private final CqlSession session;
    private final String tabela;
    private PreparedStatement inserir;
    private PreparedStatement listarPorEstudante;
    private PreparedStatement contarPorEstudante;
    private PreparedStatement ultimaPorEstudante;

    public CassandraDAO(String host, int porta, String datacenter, String keyspace) {
        this.session = CqlSession.builder()
                .addContactPoint(new InetSocketAddress(host, porta))
                .withLocalDatacenter(datacenter)
                .build();
        this.tabela = keyspace + ".publicacoes_por_estudante";
        prepararEsquema(keyspace);
        prepararComandos();
    }

    private void prepararEsquema(String keyspace) {
        session.execute("CREATE KEYSPACE IF NOT EXISTS " + keyspace
                + " WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1}");
        session.execute("CREATE TABLE IF NOT EXISTS " + tabela + " ("
                + "estudante_id text, "
                + "data_hora timestamp, "
                + "publicacao_id uuid, "
                + "conteudo text, "
                + "PRIMARY KEY ((estudante_id), data_hora, publicacao_id)"
                + ") WITH CLUSTERING ORDER BY (data_hora DESC, publicacao_id DESC)"
        );
    }

        private void prepararComandos() {
        inserir = session.prepare("INSERT INTO " + tabela
                + " (estudante_id, data_hora, publicacao_id, conteudo) VALUES (?, ?, ?, ?)"
        );

        listarPorEstudante = session.prepare("SELECT estudante_id, publicacao_id, conteudo, data_hora FROM "
                + tabela + " WHERE estudante_id = ?"
        );

        contarPorEstudante = session.prepare("SELECT COUNT(*) FROM " + tabela + " WHERE estudante_id = ?");

        ultimaPorEstudante = session.prepare("SELECT estudante_id, publicacao_id, conteudo, data_hora FROM "
                + tabela + " WHERE estudante_id = ? LIMIT 1"
        );
    }

    public void inserirPublicacao(Publicacao p) {
        session.execute(inserir.bind(p.estudanteId(), p.dataHora(), p.id(), p.conteudo()));
    }

    public List<Publicacao> listarPublicacoes(String estudanteId) {
        List<Publicacao> resultado = new ArrayList<>();
        for (Row row : session.execute(listarPorEstudante.bind(estudanteId))) {
            resultado.add(converter(row));
        }
        return resultado;
    }

    public long contarPublicacoes(String estudanteId) {
        Row row = session.execute(contarPorEstudante.bind(estudanteId)).one();
        return row == null ? 0L : row.getLong(0);
    }

    public Optional<Publicacao> buscarMaisRecente(String estudanteId) {
        Row row = session.execute(ultimaPorEstudante.bind(estudanteId)).one();
        return Optional.ofNullable(row).map(this::converter);
    }

    private Publicacao converter(Row row) {
        UUID id = row.getUuid("publicacao_id");
        Instant dataHora = row.getInstant("data_hora");
        return new Publicacao(id, row.getString("estudante_id"), row.getString("conteudo"), dataHora);
    }

    @Override
    public void close() {
        session.close();
    }
}