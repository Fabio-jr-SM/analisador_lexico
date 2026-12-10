# Codigo gerado pela linguagem proposta
from dataclasses import dataclass, field

@dataclass
class Aluno:
    id: int = 0
    nome: str = ''
    notas: list[float] = field(default_factory=list)
    media: float = 0.0

g_totalOperacoes = 0
QTD_NOTAS = 0
def calcularMedia(notas, qtd):
    soma = 0.0
    i = 0
    soma = 0.0
    i = 0
    while i < qtd:
        soma = soma + notas [ i ]
        i += 1
    return soma / qtd

def atualizarMedia(a):
    a . media = calcularMedia ( a . notas , QTD_NOTAS )
    g_totalOperacoes += 1

def main():
    i = 0
    QTD_NOTAS = 3
    turma = [Aluno()] * (3 )
    print("Registro de alunos")
    i = 0
    while i < QTD_NOTAS:
        print(turma [ i ] . nome)
        i += 1

if __name__ == '__main__':
    main()
