package br.edu.analisador;

import java.util.List;

/** Símbolo declarado no programa. */
public record Simbolo(String nome, Tipo tipo, boolean metodo, List<Tipo> parametros, boolean referencia, Token token) {
    public static Simbolo variavel(String nome, Tipo tipo, Token token) {
        return new Simbolo(nome, tipo, false, List.of(), false, token);
    }
    public static Simbolo metodo(String nome, Tipo retorno, List<Tipo> parametros, Token token) {
        return new Simbolo(nome, retorno, true, List.copyOf(parametros), false, token);
    }
}
