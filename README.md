# Analisador semântico da linguagem proposta

Projeto Maven em Java 17 para análise léxica, sintática e semântica da linguagem proposta. A estrutura entregue é organizada como um único projeto Maven; o diretório legado `analisador_sintatico` foi removido.

## Regras semânticas implementadas

- declaração única de variáveis, campos, registros e métodos;
- resolução de identificadores em escopos aninhados;
- tipos `int`, `float`, `String`, `boolean`, `void`, registros e vetores;
- compatibilidade de atribuições e inicializações (`int` pode promover para `float`);
- operadores aritméticos, relacionais e lógicos;
- índice inteiro e acesso a campos de `record`;
- chamadas de método com quantidade e tipos de argumentos;
- `return` compatível com o tipo do método;
- condição de `if`/`while`, tipos de `for`, `new` e incremento.

## Compilar e executar

```text
mvn clean package
java -jar target/analisador-semantico-1.0.0.jar exemplos/RegistroAlunos.lg
```

O programa recebe exatamente um arquivo na linha de comando. Códigos: `0` válido, `1` uso/leitura, `2` léxico e `3` sintático/semântico.

O exemplo entregue está em [exemplos/RegistroAlunos.lg](exemplos/RegistroAlunos.lg).

## Entrega limpa

Antes de compactar, execute `mvn clean` para remover `target/`. Compacte a pasta do projeto sem incluir artefatos gerados.
