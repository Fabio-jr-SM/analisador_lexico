package br.edu.analisador;

import java.util.*;

/** Gera Python a partir dos tokens validados pela analise semantica. */
public final class GeradorCodigoPython {
    private final List<Token> tokens;
    private final StringBuilder out = new StringBuilder();
    private int pos;
    private int nivel;

    public GeradorCodigoPython(List<Token> tokens) { this.tokens = tokens; }

    public String gerar() {
        linha("# Codigo gerado pela linguagem proposta"); linha("from dataclasses import dataclass, field"); linha("");
        consumir("program"); consumirTipo(TipoToken.IDENTIFICADOR); consumir("{");
        while (!lex("}") && !fim()) { if (lex("record")) registro(); else membro(); }
        consumir("}");
        if (!out.toString().contains("if __name__")) { linha(""); linha("if __name__ == '__main__':"); nivel++; linha("main()"); nivel--; }
        return out.toString();
    }

    private void registro() {
        consumir("record"); String nome = consumirTipo(TipoToken.IDENTIFICADOR); consumir("{");
        linha("@dataclass"); linha("class " + nome + ":"); nivel++;
        if (lex("}")) linha("pass");
        while (!lex("}")) { String tipo = consumirTipo(null); boolean vetor = aceita("["); if (vetor) consumir("]");
            while (true) { String campo = consumirTipo(TipoToken.IDENTIFICADOR); String valor = aceita("=") ? expressaoAte(";") : (vetor ? "field(default_factory=list)" : padrao(tipo, false)); linha(campo + ": " + pyTipo(tipo, vetor) + " = " + valor); if (!aceita(",")) break; } consumir(";"); }
        nivel--; consumir("}"); linha("");
    }

    private void membro() {
        String tipo = consumirTipo(null); boolean vetor = aceita("["); if (vetor) consumir("]"); String nome = consumirTipo(TipoToken.IDENTIFICADOR);
        if (lex("(")) metodo(tipo, nome); else { String valor = aceita("=") ? expressaoAte(";") : padrao(tipo, vetor); while (aceita(",")) { String n=consumirTipo(TipoToken.IDENTIFICADOR); if (aceita("=")) valor=expressaoAte(",", ";"); } consumir(";"); linha(nome + " = " + valor); }
    }

    private void metodo(String tipo, String nome) {
        consumir("("); List<String> params = new ArrayList<>();
        if (!lex(")")) do { aceita("ref"); consumirTipo(null); aceita("["); if (tokens.get(pos-1).lexema().equals("[")) consumir("]"); params.add(consumirTipo(TipoToken.IDENTIFICADOR)); } while (aceita(","));
        consumir(")"); linha("def " + nome + "(" + String.join(", ", params) + "):"); nivel++; bloco(); nivel--; linha("");
        if (nome.equals("main")) linha("if __name__ == '__main__':\n    main()" );
    }

    private void bloco() {
        consumir("{"); boolean vazio = true;
        while (!lex("}") && !fim()) { comando(); vazio = false; }
        if (vazio) linha("pass"); consumir("}");
    }

    private void comando() {
        if (aceita(";")) return;
        if (lex("{")) { bloco(); return; }
        if (lex("if") || lex("while")) { String p=consumirTipo(null); String c=parenteses(); linha(p + " " + expr(c) + ":"); nivel++; blocoOuComando(); nivel--; if (aceita("else")) { linha("else:"); nivel++; blocoOuComando(); nivel--; } return; }
        if (lex("for")) { forPython(); return; }
        if (aceita("return")) { String e=expressaoAte(";"); linha("return" + (e.isBlank()?"":" " + expr(e))); return; }
        if (aceita("print")) { consumir("("); String e=expressaoAte(")"); consumir(")"); consumir(";"); linha("print(" + expr(e) + ")"); return; }
        if (declaracao()) return;
        linha(expr(expressaoAte(";")));
    }

    private boolean declaracao() {
        if (!inicioTipo()) return false;
        String tipo=consumirTipo(null); boolean vetor=aceita("["); if(vetor) consumir("]"); String n=consumirTipo(TipoToken.IDENTIFICADOR);
        String valor=aceita("=")?expressaoAte(",",";"):padrao(tipo,vetor); linha(n + " = " + expr(valor));
        while(aceita(",")){n=consumirTipo(TipoToken.IDENTIFICADOR); valor=aceita("=")?expressaoAte(",",";"):padrao(tipo,vetor); linha(n+" = "+expr(valor));} consumir(";"); return true;
    }

    private void forPython() {
        consumir("for"); consumir("("); String init=expressaoAte(";"); consumir(";"); String cond=expressaoAte(";"); consumir(";"); String passo=expressaoAte(")"); consumir(")");
        if (!init.isBlank()) linha(expr(init)); linha("while " + expr(cond) + ":"); nivel++; blocoOuComando(); if (!passo.isBlank()) linha(expr(passo)); nivel--;
    }
    private void blocoOuComando(){ if(lex("{")) bloco(); else comando(); }
    private String parenteses(){ consumir("("); String s=expressaoAte(")"); consumir(")"); return s; }

    private String expressaoAte(String... finais) { Set<String> f=Set.of(finais); StringBuilder s=new StringBuilder(); int par=0;
        while(!fim()){ String x=atual().lexema(); if(par==0 && f.contains(x)) break; if(x.equals("("))par++; if(x.equals(")"))par--; if(s.length()>0)s.append(' '); s.append(x); avancar(); } return s.toString(); }
    private String expr(String s){ return s.replace("&&"," and ").replace("||"," or ").replace("true","True").replace("false","False").replace("! ="," != ").replace("! ","not ").replaceAll("([A-Za-z_][A-Za-z0-9_\\.]*)\\s*\\+\\+", "$1 += 1").replaceAll("([A-Za-z_][A-Za-z0-9_\\.]*)\\s*--", "$1 -= 1").replaceAll("new\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\[\\s*([^]]+)\\s*\\]", "[$1()] * ($2)"); }
    private String pyTipo(String t,boolean v){ return v?"list["+pyTipo(t,false)+"]":(t.equals("String")?"str":t.equals("int")?"int":t.equals("float")?"float":t.equals("boolean")?"bool":t); }
    private String padrao(String t,boolean v){ if(v)return "[]"; if(t.equals("String"))return "''"; if(t.equals("float"))return "0.0"; if(t.equals("boolean"))return "False"; if(t.equals("int"))return "0"; return t+"()"; }
    private boolean inicioTipo(){ return Set.of("int","float","String","boolean","void").contains(atual().lexema()) || (atual().tipo()==TipoToken.IDENTIFICADOR && pos+1<tokens.size() && (tokens.get(pos+1).tipo()==TipoToken.IDENTIFICADOR || tokens.get(pos+1).lexema().equals("["))); }
    private boolean fim(){return atual().tipo()==TipoToken.FIM_ARQUIVO;} private boolean lex(String s){return s.equals(atual().lexema());} private boolean aceita(String s){if(lex(s)){avancar();return true;}return false;}
    private void consumir(String s){if(!aceita(s))throw new IllegalArgumentException("Gerador: esperado '"+s+"', encontrado '"+atual().lexema()+"'");} private String consumirTipo(TipoToken t){if(t!=null&&atual().tipo()!=t)throw new IllegalArgumentException("Gerador: token inesperado");String s=atual().lexema();avancar();return s;}
    private Token atual(){return tokens.get(Math.min(pos,tokens.size()-1));} private void avancar(){if(!fim())pos++;} private void linha(String s){out.append("    ".repeat(Math.max(0,nivel))).append(s).append('\n');}
}
