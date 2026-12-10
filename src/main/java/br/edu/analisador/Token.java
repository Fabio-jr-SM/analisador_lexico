package br.edu.analisador;

/** Um token e sua posição no arquivo de entrada. */
public record Token(TipoToken tipo, String lexema, int linha, int coluna) {
    @Override
    public String toString() {
        return String.format("%d:%d <%s, \"%s\">", linha, coluna, tipo, escapar(lexema));
    }

    private static String escapar(String valor) {
        return valor.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t").replace("\"", "\\\"");
    }
}
