package br.edu.analisador;

import java.util.*;

/** Parser descendente que executa as verificacoes semanticas da linguagem. */
public final class AnalisadorSemantico {
    private static final Set<String> TIPOS = Set.of("int", "float", "String", "boolean", "void");
    private static final Set<String> REL = Set.of("==", "!=", "<", "<=", ">", ">=");
    private final List<Token> tokens;
    private final Map<String, Tipo> registros = new HashMap<>();
    private final Map<String, Map<String, Simbolo>> campos = new HashMap<>();
    private final Map<String, Simbolo> globais = new HashMap<>();
    private final Deque<Map<String, Simbolo>> escopos = new ArrayDeque<>();
    private int pos;
    private Tipo retorno;
    private boolean temMain;

    public AnalisadorSemantico(List<Token> tokens) { this.tokens = tokens; }

    public void analisar() {
        programa(); consumir(TipoToken.FIM_ARQUIVO, "fim do arquivo");
        if (!temMain) erro(atual(), "o programa deve declarar void main()");
    }

    private void programa() {
        consumirLex("program"); consumir(TipoToken.IDENTIFICADOR, "nome do programa"); consumirLex("{");
        while (!lex("}") && !fim()) { if (lex("record")) registro(); else membroGlobal(); }
        consumirLex("}");
    }

    private void registro() {
        consumirLex("record"); Token n = consumir(TipoToken.IDENTIFICADOR, "nome do registro");
        declarar(registros, n.lexema(), new Tipo(n.lexema()), n); consumirLex("{");
        Map<String, Simbolo> tabela = new HashMap<>();
        while (!lex("}")) declaracao(tabela);
        consumirLex("}"); campos.put(n.lexema(), tabela);
    }

    private void membroGlobal() {
        Tipo t = tipo(true); Token n = consumir(TipoToken.IDENTIFICADOR, "nome do membro");
        if (lex("(")) metodo(t, n); else declaracaoRestante(globais, t, n);
    }

    private void metodo(Tipo retornoMetodo, Token n) {
        consumirLex("("); List<Tipo> tipos = new ArrayList<>(); List<Token> nomes = new ArrayList<>();
        if (!lex(")")) do { aceita("ref"); tipos.add(vetor(tipo(false))); nomes.add(consumir(TipoToken.IDENTIFICADOR, "nome do parametro")); } while (aceita(","));
        consumirLex(")");
        declarar(globais, n.lexema(), Simbolo.metodo(n.lexema(), retornoMetodo, tipos, n), n);
        if (n.lexema().equals("main")) { if (!retornoMetodo.equals(Tipo.VOID) || !tipos.isEmpty()) erro(n, "main deve ser void e sem parametros"); temMain = true; }
        Tipo anterior = retorno; retorno = retornoMetodo; abrir();
        for (int i = 0; i < nomes.size(); i++) declarar(escopo(), nomes.get(i).lexema(), Simbolo.variavel(nomes.get(i).lexema(), tipos.get(i), nomes.get(i)), nomes.get(i));
        bloco(); fechar(); retorno = anterior;
    }

    private void bloco() { consumirLex("{"); abrir(); while (!lex("}") && !fim()) comando(); consumirLex("}"); fechar(); }

    private void comando() {
        if (aceita(";")) return;
        if (lex("{")) { bloco(); return; }
        if (lex("for")) { comandoFor(); return; }
        if (lex("if") || lex("while")) { String p = atual().lexema(); consumirLex(p); consumirLex("("); exigirBooleano(expressao().tipo, "condicao de " + p); consumirLex(")"); comandoBloco(); if (aceita("else")) comandoBloco(); return; }
        if (lex("return")) { Token t = consumirLexToken("return"); Tipo v = lex(";") ? Tipo.VOID : expressao().tipo; exigirAtribuivel(retorno, v, t); consumirLex(";"); return; }
        if (lex("print")) { consumirLex("print"); consumirLex("("); if (!lex(")")) expressao(); consumirLex(")"); consumirLex(";"); return; }
        if (inicioDeclaracao()) { declaracao(escopo()); return; }
        expressao(); consumirLex(";");
    }

    private void comandoFor() {
        consumirLex("for"); consumirLex("("); abrir();
        if (inicioDeclaracao()) declaracao(escopo()); else { expressao(); consumirLex(";"); }
        Expr cond = expressao(); if (!cond.tipo.equals(Tipo.BOOLEAN) && !cond.tipo.numerico()) erro(cond.token, "condicao do for deve ser booleana ou numerica");
        consumirLex(";"); expressao(); consumirLex(")"); comandoBloco(); fechar();
    }

    private void comandoBloco() { if (lex("{")) bloco(); else comando(); }

    private void declaracao(Map<String, Simbolo> tabela) { Tipo t = vetor(tipo(false)); Token n = consumir(TipoToken.IDENTIFICADOR, "nome da variavel"); declaracaoRestante(tabela, t, n, true); }
    private void declaracaoRestante(Map<String, Simbolo> tabela, Tipo t, Token n) { declaracaoRestante(tabela, t, n, false); }
    private void declaracaoRestante(Map<String, Simbolo> tabela, Tipo t, Token n, boolean vetorJaLido) {
        if (!vetorJaLido) t = vetor(t); declarar(tabela, n.lexema(), Simbolo.variavel(n.lexema(), t, n), n);
        if (aceita("=")) exigirAtribuivel(t, expressao().tipo, n);
        while (aceita(",")) { Token x = consumir(TipoToken.IDENTIFICADOR, "nome da variavel"); Tipo tx = vetor(t); declarar(tabela, x.lexema(), Simbolo.variavel(x.lexema(), tx, x), x); if (aceita("=")) exigirAtribuivel(tx, expressao().tipo, x); }
        consumirLex(";");
    }
    private Tipo vetor(Tipo t) { if (aceita("[")) { consumirLex("]"); return new Tipo(t.nome(), true); } return t; }

    private Expr expressao() { return atribuicao(); }
    private Expr atribuicao() { Expr e = logicoOu(); if (aceita("=")) { if (!e.lvalue) erro(e.token, "lado esquerdo deve ser variavel ou campo"); exigirAtribuivel(e.tipo, atribuicao().tipo, e.token); return new Expr(e.tipo, false, e.token); } return e; }
    private Expr logicoOu() { Expr e = logicoE(); while (aceita("||")) { exigirBooleano(logicoE().tipo, "operando de ||"); e = new Expr(Tipo.BOOLEAN, false, e.token); } return e; }
    private Expr logicoE() { Expr e = relacional(); while (aceita("&&")) { exigirBooleano(relacional().tipo, "operando de &&"); e = new Expr(Tipo.BOOLEAN, false, e.token); } return e; }
    private Expr relacional() { Expr e = soma(); while (REL.contains(atual().lexema())) { String op = atual().lexema(); avancar(); Expr d = soma(); if (op.matches("[<>=].*") && (!e.tipo.numerico() || !d.tipo.numerico())) erro(e.token, "operador " + op + " exige numeros"); if (op.equals("==") || op.equals("!=")) exigirAtribuivel(e.tipo, d.tipo, e.token); e = new Expr(Tipo.BOOLEAN, false, e.token); } return e; }
    private Expr soma() { Expr e = produto(); while (op("+", "-")) { String x = atual().lexema(); avancar(); Expr d = produto(); if (!e.tipo.numerico() || !d.tipo.numerico()) erro(e.token, "operador " + x + " exige numeros"); e = new Expr(num(e.tipo, d.tipo), false, e.token); } return e; }
    private Expr produto() { Expr e = unario(); while (op("*", "/", "%")) { String x = atual().lexema(); avancar(); Expr d = unario(); if (!e.tipo.numerico() || !d.tipo.numerico()) erro(e.token, "operador " + x + " exige numeros"); e = new Expr(num(e.tipo, d.tipo), false, e.token); } return e; }
    private Expr unario() { if (op("!", "+", "-")) { Token t = atual(); String x = t.lexema(); avancar(); Expr e = unario(); if (x.equals("!") ? !e.tipo.equals(Tipo.BOOLEAN) : !e.tipo.numerico()) erro(t, "operador " + x + " incompativel"); return new Expr(x.equals("!") ? Tipo.BOOLEAN : e.tipo, false, t); } return posfixo(); }

    private Expr posfixo() {
        Expr e = primario();
        while (true) {
            if (aceita("[")) { if (!e.tipo.vetor()) erro(e.token, "indexacao exige vetor"); if (!expressao().tipo.equals(Tipo.INT)) erro(e.token, "indice deve ser int"); consumirLex("]"); e = new Expr(e.tipo.elemento(), true, e.token); }
            else if (aceita(".")) { Token c = consumir(TipoToken.IDENTIFICADOR, "nome do campo"); Map<String, Simbolo> ts = campos.get(e.tipo.nome()); if (e.tipo.vetor() || ts == null || !ts.containsKey(c.lexema())) erro(c, "campo inexistente em " + e.tipo); e = new Expr(ts.get(c.lexema()).tipo(), true, c); }
            else if (aceita("(")) { if (!e.callable) erro(e.token, "chamada exige metodo"); Simbolo s = localizar(e.nome); List<Tipo> a = new ArrayList<>(); if (!lex(")")) { a.add(expressao().tipo); while (aceita(",")) a.add(expressao().tipo); } consumirLex(")"); if (!s.metodo() || s.parametros().size() != a.size()) erro(e.token, "argumentos incompativeis com " + e.nome); for (int i=0;i<a.size();i++) exigirAtribuivel(s.parametros().get(i), a.get(i), e.token); e = new Expr(s.tipo(), false, e.token); }
            else if (op("++", "--")) { if (!e.lvalue || !e.tipo.numerico()) erro(e.token, "incremento exige variavel numerica"); avancar(); }
            else break;
        } return e;
    }

    private Expr primario() {
        if (aceita("(")) { Expr e = expressao(); consumirLex(")"); return new Expr(e.tipo, false, e.token); }
        if (aceita("new")) { Tipo t = tipo(true); consumirLex("["); if (!expressao().tipo.equals(Tipo.INT)) erro(atual(), "tamanho deve ser int"); consumirLex("]"); return new Expr(new Tipo(t.nome(), true), false, atual()); }
        Token t = atual(); if (t.tipo() == TipoToken.INTEIRO) { avancar(); return new Expr(Tipo.INT, false, t); } if (t.tipo() == TipoToken.REAL) { avancar(); return new Expr(Tipo.FLOAT, false, t); } if (t.tipo() == TipoToken.STRING) { avancar(); return new Expr(Tipo.STRING, false, t); } if (lex("true") || lex("false")) { avancar(); return new Expr(Tipo.BOOLEAN, false, t); } if (t.tipo() == TipoToken.IDENTIFICADOR) { avancar(); Simbolo s = localizar(t.lexema()); return new Expr(s.tipo(), !s.metodo(), t, s.metodo(), t.lexema()); } erro(t, "expressao esperada"); return null;
    }

    private Tipo tipo(boolean permitirVoid) { Token t = atual(); if (TIPOS.contains(t.lexema()) && (permitirVoid || !t.lexema().equals("void"))) { avancar(); return switch (t.lexema()) { case "int" -> Tipo.INT; case "float" -> Tipo.FLOAT; case "String" -> Tipo.STRING; case "boolean" -> Tipo.BOOLEAN; default -> Tipo.VOID; }; } if (t.tipo() == TipoToken.IDENTIFICADOR && registros.containsKey(t.lexema())) { avancar(); return new Tipo(t.lexema()); } erro(t, "tipo desconhecido: " + t.lexema()); return Tipo.VOID; }
    private Tipo num(Tipo a, Tipo b) { return a.equals(Tipo.FLOAT) || b.equals(Tipo.FLOAT) ? Tipo.FLOAT : Tipo.INT; }
    private boolean inicioDeclaracao() { return TIPOS.contains(atual().lexema()) || (atual().tipo() == TipoToken.IDENTIFICADOR && pos + 1 < tokens.size() && (tokens.get(pos+1).tipo() == TipoToken.IDENTIFICADOR || tokens.get(pos+1).lexema().equals("["))); }
    private void exigirBooleano(Tipo t, String msg) { if (!t.equals(Tipo.BOOLEAN)) erro(atual(), msg + " deve ser booleano"); }
    private void exigirAtribuivel(Tipo a, Tipo b, Token t) { if (a == null || !a.compativelCom(b)) erro(t, "tipos incompativeis: esperado " + a + ", encontrado " + b); }
    private <T> void declarar(Map<String, T> map, String n, T v, Token t) { if (map.containsKey(n)) erro(t, "identificador ja declarado: " + n); map.put(n, v); }
    private Map<String, Simbolo> escopo() { return escopos.peek(); } private void abrir() { escopos.push(new HashMap<>()); } private void fechar() { escopos.pop(); }
    private Simbolo localizar(String n) { for (Map<String, Simbolo> m : escopos) if (m.containsKey(n)) return m.get(n); if (globais.containsKey(n)) return globais.get(n); erro(atual(), "identificador nao declarado: " + n); return null; }
    private boolean fim() { return atual().tipo() == TipoToken.FIM_ARQUIVO; } private boolean lex(String s) { return s.equals(atual().lexema()); } private boolean op(String... s) { return Arrays.stream(s).anyMatch(this::lex); } private boolean aceita(String s) { if (lex(s)) { avancar(); return true; } return false; }
    private Token consumir(TipoToken t, String msg) { if (atual().tipo() == t) { Token x=atual(); avancar(); return x; } erro(atual(), "esperado " + msg); return atual(); } private void consumirLex(String s) { consumirLexToken(s); } private Token consumirLexToken(String s) { if (lex(s)) { Token x=atual(); avancar(); return x; } erro(atual(), "esperado '" + s + "'"); return atual(); }
    private Token atual() { return tokens.get(Math.min(pos, tokens.size()-1)); } private void avancar() { if (!fim()) pos++; } private void erro(Token t, String m) { throw new IllegalArgumentException(String.format("Erro semantico na linha %d, coluna %d: %s; encontrado '%s'", t.linha(), t.coluna(), m, t.lexema())); }
    private record Expr(Tipo tipo, boolean lvalue, Token token, boolean callable, String nome) { Expr(Tipo t, boolean l, Token x) { this(t,l,x,false,null); } }
}
