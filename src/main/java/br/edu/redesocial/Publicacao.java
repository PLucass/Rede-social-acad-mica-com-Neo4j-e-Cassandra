package br.edu.redesocial;

import java.time.Instant;
import java.util.UUID;

public record Publicacao(UUID id, String estudanteId, String conteudo, Instant dataHora) {
}