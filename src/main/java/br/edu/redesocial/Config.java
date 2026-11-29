package br.edu.redesocial;

public final class Config {

    public static final String NEO4J_URI = env("NEO4J_URI", "bolt://localhost:7687");
    public static final String NEO4J_USER = env("NEO4J_USER", "neo4j");
    public static final String NEO4J_PASSWORD = env("NEO4J_PASSWORD", "senha12345");

    public static final String CASSANDRA_HOST = env("CASSANDRA_HOST", "localhost");
    public static final int CASSANDRA_PORT = Integer.parseInt(env("CASSANDRA_PORT", "9042"));
    public static final String CASSANDRA_DC = env("CASSANDRA_DC", "datacenter1");
    public static final String CASSANDRA_KEYSPACE = env("CASSANDRA_KEYSPACE", "rede_social");

    private Config() {
    }

    private static String env(String nome, String padrao) {
        String valor = System.getenv(nome);
        return (valor == null || valor.isBlank()) ? padrao : valor;
    }
}