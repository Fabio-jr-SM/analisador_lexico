# Compilador da linguagem proposta

Projeto Maven Java 17 com o processo completo:

`arquivo .lg -> analisador lexico -> analisador sintatico/semantico -> gerador de Python`

O programa valida tokens, sintaxe, escopos, tipos, registros, vetores, metodos, chamadas e retornos. Somente quando todas as fases terminam sem erro ele grava o codigo Python.

## Compilar e executar

```text
mvn clean package
java -jar target/analisador-gerador-1.0.0.jar exemplos/RegistroAlunos.lg
```

Por padrao, a saida e gravada ao lado da entrada com a extensao `.py`. Tambem e possivel informar o caminho da saida:

```text
java -jar target/analisador-gerador-1.0.0.jar exemplos/RegistroAlunos.lg saida/RegistroAlunos.py
```

Saidas do programa:

- `0`: todas as fases concluidas e codigo Python gerado;
- `1`: erro de uso ou leitura/escrita;
- `2`: erro lexico;
- `3`: erro sintatico ou semantico.

O exemplo entregue esta em [exemplos/RegistroAlunos.lg](exemplos/RegistroAlunos.lg). Ao executa-lo, o compilador produz `exemplos/RegistroAlunos.py`.

Antes de compactar a entrega, execute `mvn clean` para remover `target/`.
