package br.edu.redesocial;

import br.edu.redesocial.RedeSocialService.PublicacaoComAutor;
import br.edu.redesocial.RedeSocialService.RegraNegocioException;
import br.edu.redesocial.RedeSocialService.Relatorio;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    public static void main(String[] args) {
        System.out.println("Conectando aos bancos de dados...");
        try (Neo4jDAO neo4j = new Neo4jDAO(Config.NEO4J_URI, Config.NEO4J_USER, Config.NEO4J_PASSWORD);
             CassandraDAO cassandra = new CassandraDAO(Config.CASSANDRA_HOST, Config.CASSANDRA_PORT,
                     Config.CASSANDRA_DC, Config.CASSANDRA_KEYSPACE);
             Scanner in = new Scanner(System.in)) {

            neo4j.prepararEsquema();
            RedeSocialService service = new RedeSocialService(neo4j, cassandra);
            System.out.println("Conectado com sucesso!");
            executarMenu(service, in);

        } catch (Exception e) {
            System.err.println("Nao foi possivel iniciar a aplicacao: " + e.getMessage());
            System.err.println("Verifique se os bancos estao no ar (docker compose up -d) e aguarde ~1 minuto "
                    + "para o Cassandra terminar de iniciar.");
            System.exit(1);
        }
        System.out.println("Aplicacao encerrada.");
    }

    private static void executarMenu(RedeSocialService service, Scanner in) {
        while (true) {
            System.out.println();
            System.out.println("===== REDE SOCIAL ACADEMICA =====");
            System.out.println();
            System.out.println("1. Cadastrar estudante e estabelecer amizade");
            System.out.println("2. Publicar mensagem");
            System.out.println("3. Consultar amigos");
            System.out.println("4. Visualizar publicacoes dos amigos");
            System.out.println("5. Consultar relatorio de atividade da rede");
            System.out.println("0. Encerrar aplicacao");
            System.out.println();
            String opcao = ler(in, "Escolha uma opcao: ");

            try {
                switch (opcao) {
                    case "1" -> cadastrar(service, in);
                    case "2" -> publicar(service, in);
                    case "3" -> consultarAmigos(service, in);
                    case "4" -> verPublicacoes(service, in);
                    case "5" -> relatorio(service, in);
                    case "0" -> {
                        return;
                    }
                    default -> System.out.println("Opcao invalida. Escolha de 0 a 5.");
                }
            } catch (RegraNegocioException e) {
                System.out.println("Atencao: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Erro de acesso ao banco de dados: " + e.getMessage());
            }
        }
    }

        private static void cadastrar(RedeSocialService service, Scanner in) {
        String id = ler(in, "Identificador do estudante: ");
        String nome = ler(in, "Nome: ");
        String curso = ler(in, "Curso: ");
        service.cadastrarEstudante(id, nome, curso);
        System.out.println("Estudante cadastrado com sucesso!");

        while (true) {
            String idAmigo = ler(in, "Identificador de um estudante ja cadastrado para ser amigo (vazio para pular): ");
            if (idAmigo.isEmpty()) {
                System.out.println("Nenhuma amizade criada.");
                return;
            }
            try {
                Estudante amigo = service.estabelecerAmizade(id, idAmigo);
                System.out.println("Amizade criada entre " + nome + " e " + amigo.nome() + "!");
                return;
            } catch (RegraNegocioException e) {
                System.out.println("Atencao: " + e.getMessage() + " Tente novamente.");
            }
        }
    }

    private static void publicar(RedeSocialService service, Scanner in) {
        String autor = ler(in, "Identificador do autor: ");
        String conteudo = ler(in, "Conteudo da publicacao: ");
        Publicacao p = service.publicar(autor, conteudo);
        System.out.println("Publicacao registrada! ID: " + p.id() + " em " + formatar(p.dataHora()));
    }

    private static void consultarAmigos(RedeSocialService service, Scanner in) {
        String id = ler(in, "Identificador do estudante: ");
        List<Estudante> amigos = service.consultarAmigos(id);
        if (amigos.isEmpty()) {
            System.out.println("Este estudante ainda nao possui amigos cadastrados.");
            return;
        }
        System.out.println("Amigos de " + id + ":");
        for (Estudante a : amigos) {
            System.out.printf("  - [%s] %s (%s)%n", a.id(), a.nome(), a.curso());
        }
    }

    private static void verPublicacoes(RedeSocialService service, Scanner in) {
        String id = ler(in, "Identificador do estudante: ");
        List<PublicacaoComAutor> lista = service.publicacoesDosAmigos(id);
        if (lista.isEmpty()) {
            System.out.println("Nao ha publicacoes de amigos para exibir (sem amigos ou sem publicacoes).");
            return;
        }
        System.out.println("Publicacoes dos amigos (mais recentes primeiro):");
        for (PublicacaoComAutor p : lista) {
            System.out.printf("  [%s] %s: %s%n", formatar(p.dataHora()), p.nomeAutor(), p.conteudo());
        }
    }

    private static void relatorio(RedeSocialService service, Scanner in) {
        String id = ler(in, "Identificador do estudante: ");
        Relatorio r = service.relatorio(id);
        System.out.println("----- Relatorio de atividade -----");
        System.out.println("Estudante: " + r.nome());
        System.out.println("Amigos: " + r.totalAmigos());
        System.out.println("Publicacoes: " + r.totalPublicacoes());
        if (r.maisRecente().isPresent()) {
            Publicacao p = r.maisRecente().get();
            System.out.println("Publicacao mais recente: [" + formatar(p.dataHora()) + "] " + p.conteudo());
        } else {
            System.out.println("Publicacao mais recente: nenhuma publicacao a exibir.");
        }
    }

    private static String ler(Scanner in, String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "0";
    }

    private static String formatar(Instant instante) {
        return FORMATO.format(instante);
    }
}