package br.edu.analisador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Executa todas as fases e grava o codigo Python gerado. */
public final class App {
    private App() { }

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Uso: java -jar analisador-gerador-1.0.0.jar <arquivo.lg> [saida.py]");
            System.exit(1);
        }
        try {
            Path entrada = Path.of(args[0]);
            String fonte = Files.readString(entrada, StandardCharsets.UTF_8);
            List<Token> tokens = new ArrayList<>();
            AnalisadorLexico lexico = new AnalisadorLexico(fonte);
            Token token;
            do { token = lexico.proximoToken(); tokens.add(token); } while (token.tipo() != TipoToken.FIM_ARQUIVO);
            Token invalido = tokens.stream().filter(t -> t.tipo() == TipoToken.INVALIDO).findFirst().orElse(null);
            if (invalido != null) {
                System.err.printf("Erro lexico na linha %d, coluna %d: '%s'%n", invalido.linha(), invalido.coluna(), invalido.lexema());
                System.exit(2);
            }
            new AnalisadorSemantico(tokens).analisar();
            String codigo = new GeradorCodigoPython(tokens).gerar();
            Path saida = args.length == 2 ? Path.of(args[1]) : trocarExtensao(entrada);
            Files.writeString(saida, codigo, StandardCharsets.UTF_8);
            System.out.println("Analise lexica, sintatica e semantica concluida com SUCESSO.");
            System.out.println("Codigo Python gerado em: " + saida.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Erro de leitura/escrita: " + e.getMessage());
            System.exit(1);
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
            System.exit(3);
        }
    }

    private static Path trocarExtensao(Path entrada) {
        String nome = entrada.getFileName().toString();
        int ponto = nome.lastIndexOf('.');
        nome = (ponto > 0 ? nome.substring(0, ponto) : nome) + ".py";
        return entrada.resolveSibling(nome);
    }
}
