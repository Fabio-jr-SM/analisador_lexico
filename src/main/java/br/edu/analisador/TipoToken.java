package br.edu.analisador;

/** Categorias produzidas pelo analisador léxico. */
public enum TipoToken {
    PALAVRA_RESERVADA,
    IDENTIFICADOR,
    INTEIRO,
    REAL,
    STRING,
    OPERADOR,
    DELIMITADOR,
    FIM_ARQUIVO,
    INVALIDO
}
