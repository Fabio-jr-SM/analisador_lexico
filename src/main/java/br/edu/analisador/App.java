package br.edu.analisador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Ponto de entrada: java -jar analisador-semantico-1.0.0.jar <arquivo> */
public final class App {
    private App() { }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: java -jar analisador-semantico-1.0.0.jar <arquivo-da-linguagem>");
            System.exit(1);
        }
        try {
            String fonte = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8);
            AnalisadorLexico lexico = new AnalisadorLexico(fonte);
            List<Token> tokens = new ArrayList<>();
            Token token;
            do { token = lexico.proximoToken(); tokens.add(token); } while (token.tipo() != TipoToken.FIM_ARQUIVO);
            Token invalido = tokens.stream().filter(t -> t.tipo() == TipoToken.INVALIDO).findFirst().orElse(null);
            if (invalido != null) {
                System.err.printf("Erro léxico na linha %d, coluna %d: lexema inválido '%s'%n", invalido.linha(), invalido.coluna(), invalido.lexema());
                System.exit(2);
            }
            new AnalisadorSemantico(tokens).analisar();
            System.out.println("Análise semântica concluída com SUCESSO! Programa válido.");
        } catch (IOException e) {
            System.err.println("Não foi possível ler o arquivo: " + e.getMessage());
            System.exit(1);
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
            System.exit(3);
        }
    }
}
