package br.edu.analisador;

import java.util.Map;
import java.util.Set;

/**
 * Analisador léxico da linguagem proposta. Comentários e espaços são ignorados;
 * todos os demais lexemas são devolvidos como tokens, inclusive os inválidos.
 */
public final class AnalisadorLexico {
    private static final Set<String> PALAVRAS_RESERVADAS = Set.of(
            "program", "record", "int", "float", "String", "void", "ref",
            "for", "if", "else", "while", "return", "print", "new", "true", "false"
    );
    private static final Map<String, String> OPERADORES_DUPLOS = Map.of(
            "==", "==", "!=", "!=", "<=", "<=", ">=", ">=", "++", "++",
            "--", "--", "&&", "&&", "||", "||"
    );

    private final String fonte;
    private int pos;
    private int linha = 1;
    private int coluna = 1;

    public AnalisadorLexico(String fonte) {
        this.fonte = fonte == null ? "" : fonte;
    }

    public Token proximoToken() {
        ignorarEspacosEComentarios();
        if (fim()) return new Token(TipoToken.FIM_ARQUIVO, "", linha, coluna);

        int linhaInicial = linha;
        int colunaInicial = coluna;
        char atual = peek();

        if (Character.isLetter(atual) || atual == '_') {
            String lexema = consumirIdentificador();
            TipoToken tipo = PALAVRAS_RESERVADAS.contains(lexema)
                    ? TipoToken.PALAVRA_RESERVADA : TipoToken.IDENTIFICADOR;
            return token(tipo, lexema, linhaInicial, colunaInicial);
        }
        if (Character.isDigit(atual)) return consumirNumero(linhaInicial, colunaInicial);
        if (atual == '"') return consumirString(linhaInicial, colunaInicial);

        String dois = fim(1) ? "" : fonte.substring(pos, pos + 2);
        if (OPERADORES_DUPLOS.containsKey(dois)) {
            avancar(); avancar();
            return token(TipoToken.OPERADOR, dois, linhaInicial, colunaInicial);
        }
        if ("+-*/%=<>!".indexOf(atual) >= 0) {
            avancar();
            return token(TipoToken.OPERADOR, String.valueOf(atual), linhaInicial, colunaInicial);
        }
        if ("(){}[],;.".indexOf(atual) >= 0) {
            avancar();
            return token(TipoToken.DELIMITADOR, String.valueOf(atual), linhaInicial, colunaInicial);
        }

        avancar();
        return token(TipoToken.INVALIDO, String.valueOf(atual), linhaInicial, colunaInicial);
    }

    private Token consumirNumero(int linhaInicial, int colunaInicial) {
        int inicio = pos;
        while (!fim() && Character.isDigit(peek())) avancar();
        TipoToken tipo = TipoToken.INTEIRO;
        if (!fim() && peek() == '.' && !fim(1) && Character.isDigit(fonte.charAt(pos + 1))) {
            tipo = TipoToken.REAL;
            avancar();
            while (!fim() && Character.isDigit(peek())) avancar();
        }
        return token(tipo, fonte.substring(inicio, pos), linhaInicial, colunaInicial);
    }

    private Token consumirString(int linhaInicial, int colunaInicial) {
        int inicio = pos;
        avancar();
        boolean fechou = false;
        while (!fim()) {
            if (peek() == '\\') {
                avancar();
                if (!fim()) avancar();
            } else if (peek() == '"') {
                avancar(); fechou = true; break;
            } else if (peek() == '\n' || peek() == '\r') {
                break;
            } else {
                avancar();
            }
        }
        String lexema = fonte.substring(inicio, pos);
        return token(fechou ? TipoToken.STRING : TipoToken.INVALIDO, lexema, linhaInicial, colunaInicial);
    }

    private String consumirIdentificador() {
        int inicio = pos;
        while (!fim() && (Character.isLetterOrDigit(peek()) || peek() == '_')) avancar();
        return fonte.substring(inicio, pos);
    }

    private void ignorarEspacosEComentarios() {
        boolean continuou;
        do {
            continuou = false;
            while (!fim() && Character.isWhitespace(peek())) { avancar(); continuou = true; }
            if (fim() || peek() != '/' || fim(1)) continue;
            char seguinte = fonte.charAt(pos + 1);
            if (seguinte == '/') {
                avancar(); avancar();
                while (!fim() && peek() != '\n' && peek() != '\r') avancar();
                continuou = true;
            } else if (seguinte == '*') {
                avancar(); avancar();
                while (!fim() && !(peek() == '*' && !fim(1) && fonte.charAt(pos + 1) == '/')) avancar();
                if (!fim()) { avancar(); avancar(); }
                continuou = true;
            }
        } while (continuou);
    }

    private Token token(TipoToken tipo, String lexema, int linha, int coluna) {
        return new Token(tipo, lexema, linha, coluna);
    }
    private boolean fim() { return pos >= fonte.length(); }
    private boolean fim(int deslocamento) { return pos + deslocamento >= fonte.length(); }
    private char peek() { return fonte.charAt(pos); }
    private void avancar() {
        if (fim()) return;
        char c = fonte.charAt(pos++);
        if (c == '\n') { linha++; coluna = 1; } else { coluna++; }
    }
}
