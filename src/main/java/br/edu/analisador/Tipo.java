package br.edu.analisador;

import java.util.Objects;

/** Tipo semântico: primitivo, registro ou vetor. */
public record Tipo(String nome, boolean vetor) {
    public static final Tipo INT = new Tipo("int", false);
    public static final Tipo FLOAT = new Tipo("float", false);
    public static final Tipo STRING = new Tipo("String", false);
    public static final Tipo BOOLEAN = new Tipo("boolean", false);
    public static final Tipo VOID = new Tipo("void", false);

    public Tipo(String nome) { this(nome, false); }

    public Tipo {
        Objects.requireNonNull(nome);
        if (nome.isBlank()) throw new IllegalArgumentException("Tipo vazio");
    }

    public Tipo elemento() {
        if (!vetor) throw new IllegalStateException("Tipo não é vetor");
        return new Tipo(nome, false);
    }

    public boolean numerico() { return !vetor && (nome.equals("int") || nome.equals("float")); }
    public boolean primitivo() { return nome.equals("int") || nome.equals("float") || nome.equals("String") || nome.equals("boolean") || nome.equals("void"); }
    public boolean compativelCom(Tipo outro) {
        if (outro == null) return false;
        if (equals(outro)) return true;
        return !vetor && !outro.vetor && nome.equals("float") && outro.nome.equals("int");
    }

    @Override public String toString() { return nome + (vetor ? "[]" : ""); }
}
