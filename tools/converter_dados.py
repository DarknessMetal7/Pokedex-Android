#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Conversor de dados da Pokédex Android — By DarknessMetal7.

Lê as tabelas C dos projetos irmãos (Pokédex 3DS Edition e Pokémon
Comparator) com um tokenizer/parser de inicializadores C (não regex
frágil) e gera `app/src/main/assets/pokedex.json`, embutido no APK.

Fontes (somente leitura; nada é alterado nos projetos-fonte):
  - pokedex-3ds-edition/source/data.h     (#define dos tipos)
  - pokedex-3ds-edition/source/pokedex.c  (TIPO_NOMES, TIPO_EFETIVIDADE, POKEDEX)
  - pokedex-3ds-edition/source/guias.c    (GUIAS: evolução + sets)
  - pokedex-3ds-edition/source/formas.c   (POKE_FORMAS)
  - pokemon-comparator/source/dados_extra.c
        (ALTURA_DM, PESO_HG, LEARN_OFFSET, LEARN_MOVES, NOME_GOLPE)
  - pokemon-comparator/source/habilidades_desc.h (HAB_DESCS)

Uso:
    python3 tools/converter_dados.py [--workspace ~/workspace]

As strings das fontes são ASCII (sem acentos, limitação da fonte do
3DS). Aqui restauramos acentos apenas em palavras pt-BR conhecidas e
seguras (textos de evolução/descrição); nomes oficiais de Pokémon,
golpes, habilidades, itens e natures ficam como nos jogos.
"""

import argparse
import json
import re
import sys
from pathlib import Path


# ----------------------------------------------------------------------
# Tokenizer de C (subconjunto: comentários, strings, números, idents)
# ----------------------------------------------------------------------

class Token:
    __slots__ = ("tipo", "valor")

    def __init__(self, tipo, valor):
        self.tipo = tipo      # 'str', 'num', 'ident', 'punct'
        self.valor = valor

    def __repr__(self):
        return f"Token({self.tipo!r}, {self.valor!r})"


_ESCAPES = {"n": "\n", "t": "\t", "r": "\r", "\\": "\\", '"': '"', "'": "'", "0": "\0"}


def tokenizar(texto):
    tokens = []
    i, n = 0, len(texto)
    while i < n:
        c = texto[i]
        if c.isspace():
            i += 1
        elif texto.startswith("//", i):
            j = texto.find("\n", i)
            i = n if j < 0 else j + 1
        elif texto.startswith("/*", i):
            j = texto.find("*/", i + 2)
            if j < 0:
                raise ValueError("Comentário /* sem fechamento")
            i = j + 2
        elif c == "#":  # diretiva de pré-processador: pula a linha
            j = texto.find("\n", i)
            i = n if j < 0 else j + 1
        elif c == '"':
            i += 1
            partes = []
            while i < n and texto[i] != '"':
                if texto[i] == "\\" and i + 1 < n:
                    partes.append(_ESCAPES.get(texto[i + 1], texto[i + 1]))
                    i += 2
                else:
                    partes.append(texto[i])
                    i += 1
            if i >= n:
                raise ValueError("String sem fechamento")
            i += 1  # fecha aspas
            tokens.append(Token("str", "".join(partes)))
        elif c.isdigit() or (c == "-" and i + 1 < n and texto[i + 1].isdigit()):
            j = i + 1
            while j < n and (texto[j].isdigit() or texto[j] in "xXabcdefABCDEFuUlL"):
                j += 1
            bruto = texto[i:j].rstrip("uUlL")
            tokens.append(Token("num", int(bruto, 0)))
            i = j
        elif c.isalpha() or c == "_":
            j = i + 1
            while j < n and (texto[j].isalnum() or texto[j] == "_"):
                j += 1
            tokens.append(Token("ident", texto[i:j]))
            i = j
        else:
            tokens.append(Token("punct", c))
            i += 1
    return tokens


class ParserInicializador:
    """Parser recursivo de inicializadores C: { a, "b", {c, d}, ... }."""

    def __init__(self, tokens, pos=0):
        self.tokens = tokens
        self.pos = pos

    def _atual(self):
        return self.tokens[self.pos] if self.pos < len(self.tokens) else None

    def _esperar(self, valor):
        t = self._atual()
        if t is None or t.tipo != "punct" or t.valor != valor:
            raise ValueError(f"Esperava '{valor}', achei {t!r} (pos {self.pos})")
        self.pos += 1

    def valor(self):
        t = self._atual()
        if t is None:
            raise ValueError("Fim inesperado dos tokens")
        if t.tipo == "punct" and t.valor == "{":
            return self.lista()
        self.pos += 1
        if t.tipo in ("str", "num"):
            return t.valor
        if t.tipo == "ident":
            if t.valor in ("NULL",):
                return None
            return ("ident", t.valor)  # ex.: T_FOGO — resolvido depois
        raise ValueError(f"Token inesperado: {t!r}")

    def lista(self):
        self._esperar("{")
        itens = []
        while True:
            t = self._atual()
            if t is not None and t.tipo == "punct" and t.valor == "}":
                self.pos += 1
                return itens
            itens.append(self.valor())
            t = self._atual()
            if t is not None and t.tipo == "punct" and t.valor == ",":
                self.pos += 1
            elif t is not None and t.tipo == "punct" and t.valor == "}":
                continue
            else:
                raise ValueError(f"Esperava ',' ou '}}', achei {t!r} (pos {self.pos})")


def extrair_array(texto, nome):
    """Acha `nome ... = { ... };` e devolve o inicializador parseado."""
    tokens = tokenizar(texto)
    for i, t in enumerate(tokens):
        if t.tipo == "ident" and t.valor == nome:
            # procura '=' seguido de '{' logo depois (pulando [..])
            j = i + 1
            while j < len(tokens) and not (
                tokens[j].tipo == "punct" and tokens[j].valor in ("=", ";")
            ):
                j += 1
            if (
                j + 1 < len(tokens)
                and tokens[j].valor == "="
                and tokens[j + 1].tipo == "punct"
                and tokens[j + 1].valor == "{"
            ):
                return ParserInicializador(tokens, j + 1).valor()
    raise ValueError(f"Array {nome} não encontrado")


def extrair_defines(texto):
    """#define NOME valor (número ou outro identificador)."""
    defines = {}
    for linha in texto.splitlines():
        m = re.match(r"\s*#define\s+([A-Za-z_]\w*)\s+(\S+)\s*$", linha)
        if m:
            defines[m.group(1)] = m.group(2)
    return defines


# ----------------------------------------------------------------------
# Restauração segura de acentos (só palavras pt-BR conhecidas)
# ----------------------------------------------------------------------

_ACENTOS = {
    # tipos e termos centrais
    "Pokemon": "Pokémon", "Pokemons": "Pokémon",
    "Agua": "Água", "agua": "água", "Aco": "Aço", "aco": "aço",
    "Eletrico": "Elétrico", "Eletricos": "Elétricos",
    "eletrico": "elétrico", "eletricos": "elétricos",
    "Psiquico": "Psíquico", "psiquico": "psíquico",
    "Dragao": "Dragão", "dragao": "dragão", "dragoes": "dragões",
    # evoluções / descrições de forma
    "nivel": "nível", "niveis": "níveis",
    "Nao": "Não", "nao": "não",
    "Evolucao": "Evolução", "evolucao": "evolução", "evolucoes": "evoluções",
    "Mascara": "Máscara", "mascara": "máscara",
    "Poco": "Poço", "poco": "poço",
    "Heroi": "Herói", "heroi": "herói",
    "Geracao": "Geração", "geracao": "geração",
    "regiao": "região", "especie": "espécie", "especies": "espécies",
    "crepusculo": "crepúsculo", "manha": "manhã", "amanha": "amanhã",
    # descrições de habilidades
    "usuario": "usuário", "usuarios": "usuários",
    "maximo": "máximo", "maxima": "máxima",
    "precisao": "precisão", "critico": "crítico", "criticos": "críticos",
    "proximo": "próximo", "ultimo": "último", "ultima": "última",
    "fisico": "físico", "fisicos": "físicos",
    "unico": "único", "unica": "única",
    "tambem": "também", "alem": "além", "apos": "após",
    "lancada": "lançada", "lancado": "lançado",
    "condicao": "condição", "condicoes": "condições",
    "reducao": "redução", "protecao": "proteção", "duracao": "duração",
    "adormeca": "adormeça", "adversario": "adversário",
    "adversarios": "adversários", "familia": "família",
    "historia": "história", "memoria": "memória",
    "vitoria": "vitória", "forca": "força", "forcas": "forças",
    "odio": "ódio", "furia": "fúria", "panico": "pânico",
    "saude": "saúde", "remedio": "remédio", "remedios": "remédios",
    "antidoto": "antídoto", "bacteria": "bactéria", "virus": "vírus",
    "infeccao": "infecção", "inflamacao": "inflamação",
    "lesao": "lesão", "punicao": "punição", "premio": "prêmio",
    "trofeu": "troféu", "titulo": "título", "titulos": "títulos",
    "funcao": "função", "funcoes": "funções", "papeis": "papéis",
    "obrigacao": "obrigação", "padrao": "padrão", "padroes": "padrões",
    "categoria": "categoria", "serie": "série", "series": "séries",
    "sequencia": "sequência", "organizacao": "organização",
    "metodo": "método", "tecnica": "técnica", "tecnicas": "técnicas",
    "ciencia": "ciência", "matematica": "matemática",
    "fisica": "física", "quimica": "química", "politica": "política",
    "religiao": "religião", "musica": "música", "danca": "dança",
    "justica": "justiça", "injustica": "injustiça",
    "ciume": "ciúme", "ganancia": "ganância", "luxuria": "luxúria",
    "preguica": "preguiça", "vinganca": "vingança", "perdao": "perdão",
    "sacrificio": "sacrifício", "habito": "hábito", "habitos": "hábitos",
    "tradicao": "tradição", "cerimonia": "cerimônia",
    "celebracao": "celebração", "aniversario": "aniversário",
    "divorcio": "divórcio", "separacao": "separação",
    "uniao": "união", "reuniao": "reunião", "reunioes": "reuniões",
    "excursao": "excursão", "expedicao": "expedição",
    "missao": "missão", "profissao": "profissão",
    "negocio": "negócio", "negocios": "negócios",
    "industria": "indústria", "comercio": "comércio",
    "clinica": "clínica", "farmacia": "farmácia", "hoteis": "hotéis",
    "estacao": "estação", "praca": "praça", "pracas": "praças",
    "provincia": "província", "pais": "país", "paises": "países",
    "nacao": "nação", "ceu": "céu", "trovao": "trovão",
    "relampago": "relâmpago", "fumaca": "fumaça",
    "faisca": "faísca", "explosao": "explosão", "colisao": "colisão",
    "arranhao": "arranhão", "atracao": "atração",
    "recuperacao": "recuperação", "restauracao": "restauração",
    "comeca": "começa", "esta": "está",
    "ate": "até", "entao": "então", "ja": "já",
    "aspero": "áspero", "umido": "úmido",
    "translucido": "translúcido", "plastico": "plástico",
    "perola": "pérola", "sitio": "sítio",
    "coracao": "coração", "mao": "mão", "maos": "mãos",
    "chao": "chão", "irmao": "irmão", "capitao": "capitão",
    "campeao": "campeão", "leao": "leão", "aviao": "avião",
    "botao": "botão", "portao": "portão", "verao": "verão",
    "orgao": "órgão", "sotao": "sótão", "porao": "porão",
    "grao": "grão", "vao": "vão", "sao": "são", "Sao": "São",
    "estao": "estão", "serao": "serão", "terao": "terão",
    "farao": "farão", "dirao": "dirão", "virao": "virão",
    "poderao": "poderão", "deverao": "deverão",
    "saberao": "saberão", "haverao": "haverão",
    "ficarao": "ficarão", "chegarao": "chegarão",
    "voltarao": "voltarão", "sairao": "sairão",
    "cairao": "cairão", "subirao": "subirão",
    "descerao": "descerão", "crescerao": "crescerão",
    "aparecerao": "aparecerão", "acontecerao": "acontecerão",
    "continuarao": "continuarão", "comecarao": "começarão",
    "terminarao": "terminarão", "acabarao": "acabarão",
    "saida": "saída", "avanco": "avanço",
    "invencao": "invenção", "criacao": "criação",
    "producao": "produção", "construcao": "construção",
    "destruicao": "destruição", "transformacao": "transformação",
    "alteracao": "alteração", "modificacao": "modificação",
    "adaptacao": "adaptação", "revolucao": "revolução",
    "resolucao": "resolução", "solucao": "solução",
    "execucao": "execução", "introducao": "introdução",
    "conclusao": "conclusão", "inclusao": "inclusão",
    "exclusao": "exclusão", "discussao": "discussão",
    "permissao": "permissão", "admissao": "admissão",
    "emissao": "emissão", "transmissao": "transmissão",
    "comissao": "comissão", "omissao": "omissão",
    "decisao": "decisão", "divisao": "divisão",
    "revisao": "revisão", "visao": "visão",
    "ilusao": "ilusão", "confusao": "confusão",
    "invasao": "invasão", "evasao": "evasão",
    "persuasao": "persuasão", "ocasiao": "ocasião",
    "razao": "razão", "mudanca": "mudança", "mudancas": "mudanças",
    "alianca": "aliança", "esperanca": "esperança",
    "seguranca": "segurança", "lembranca": "lembrança",
    "crianca": "criança", "doenca": "doença",
    "sentenca": "sentença", "licenca": "licença",
    "compreensao": "compreensão", "extensao": "extensão",
    "dimensao": "dimensão", "tensao": "tensão",
    "pressao": "pressão", "expressao": "expressão",
    "impressao": "impressão", "depressao": "depressão",
    "opressao": "opressão", "repressao": "repressão",
    "supressao": "supressão", "progressao": "progressão",
    "agressao": "agressão", "possessao": "possessão",
    "obsessao": "obsessão", "confissao": "confissão",
}

_PADRAO_PALAVRA = re.compile(r"[A-Za-z]+")


def restaurar_acentos(texto):
    if not texto:
        return texto
    return _PADRAO_PALAVRA.sub(lambda m: _ACENTOS.get(m.group(0), m.group(0)), texto)


# ----------------------------------------------------------------------
# Conversão
# ----------------------------------------------------------------------

def resolver_tipo(valor, tipos_por_nome):
    if isinstance(valor, tuple) and valor[0] == "ident":
        nome = valor[1]
        if nome not in tipos_por_nome:
            raise ValueError(f"Identificador de tipo desconhecido: {nome}")
        return tipos_por_nome[nome]
    if isinstance(valor, int):
        return valor
    raise ValueError(f"Tipo inesperado: {valor!r}")


def converter_set(bruto):
    item, hab, nature, golpes, sugestao = bruto
    return {
        "item": item,
        "habilidade": hab,
        "nature": nature,
        "golpes": [g for g in golpes if g],
        "sugestao": bool(sugestao),
    }


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument(
        "--workspace",
        default=str(Path.home() / "workspace"),
        help="Pasta workspace com pokedex-3ds-edition/ e pokemon-comparator/",
    )
    ap.add_argument(
        "--saida",
        default=str(Path(__file__).resolve().parent.parent
                    / "app/src/main/assets/pokedex.json"),
        help="Arquivo JSON de saída",
    )
    args = ap.parse_args()
    ws = Path(args.workspace).expanduser()

    def ler(rel):
        caminho = ws / rel
        if not caminho.exists():
            sys.exit(f"Fonte não encontrada: {caminho}")
        return caminho.read_text(encoding="utf-8", errors="strict")

    data_h = ler("pokedex-3ds-edition/source/data.h")
    pokedex_c = ler("pokedex-3ds-edition/source/pokedex.c")
    guias_c = ler("pokedex-3ds-edition/source/guias.c")
    formas_c = ler("pokedex-3ds-edition/source/formas.c")
    dados_extra_c = ler("pokemon-comparator/source/dados_extra.c")
    hab_desc_h = ler("pokemon-comparator/source/habilidades_desc.h")

    # Tipos: #define T_X n (data.h) + apelidos (#define FOG T_FOGO, pokedex.c)
    defines = {}
    defines.update(extrair_defines(data_h))
    defines.update(extrair_defines(pokedex_c))

    def resolver_define(nome, vistos=None):
        vistos = vistos or set()
        if nome in vistos:
            raise ValueError(f"#define circular: {nome}")
        vistos.add(nome)
        valor = defines[nome]
        return int(valor) if valor.lstrip("-").isdigit() else resolver_define(valor, vistos)

    tipos_por_nome = {
        nome: resolver_define(nome)
        for nome in defines
        if nome.startswith("T_") or len(nome) == 3
    }

    tipo_nomes_brutos = extrair_array(pokedex_c, "TIPO_NOMES")
    if len(tipo_nomes_brutos) != 19:
        sys.exit(f"TIPO_NOMES deveria ter 19 entradas, tem {len(tipo_nomes_brutos)}")
    tipo_nomes = [restaurar_acentos(n) for n in tipo_nomes_brutos[:18]]

    efetividade = extrair_array(pokedex_c, "TIPO_EFETIVIDADE")
    if len(efetividade) != 18 or any(len(l) != 18 for l in efetividade):
        sys.exit("TIPO_EFETIVIDADE deveria ser 18x18")

    especies_brutas = extrair_array(pokedex_c, "POKEDEX")
    guias_brutos = extrair_array(guias_c, "GUIAS")
    formas_brutas = extrair_array(formas_c, "POKE_FORMAS")
    altura = extrair_array(dados_extra_c, "ALTURA_DM")
    peso = extrair_array(dados_extra_c, "PESO_HG")
    learn_offset = extrair_array(dados_extra_c, "LEARN_OFFSET")
    learn_moves = extrair_array(dados_extra_c, "LEARN_MOVES")
    nome_golpe = extrair_array(dados_extra_c, "NOME_GOLPE")
    hab_descs = extrair_array(hab_desc_h, "HAB_DESCS")

    # Validações de contagem (falha alto se a fonte mudar de formato)
    erros = []
    if len(especies_brutas) != 1025:
        erros.append(f"POKEDEX: {len(especies_brutas)} espécies (esperado 1025)")
    if len(guias_brutos) != 1025:
        erros.append(f"GUIAS: {len(guias_brutos)} guias (esperado 1025)")
    if len(formas_brutas) != 297:
        erros.append(f"POKE_FORMAS: {len(formas_brutas)} formas (esperado 297)")
    if len(altura) != 1026 or len(peso) != 1026:
        erros.append(f"ALTURA_DM/PESO_HG: {len(altura)}/{len(peso)} (esperado 1026)")
    if len(learn_offset) != 1027:
        erros.append(f"LEARN_OFFSET: {len(learn_offset)} (esperado 1027)")
    if learn_offset and learn_offset[-1] != len(learn_moves):
        erros.append(
            f"LEARN_OFFSET final {learn_offset[-1]} != LEARN_MOVES {len(learn_moves)}"
        )
    if erros:
        sys.exit("Validação falhou:\n- " + "\n- ".join(erros))

    guias_por_dex = {g[0]: g for g in guias_brutos}

    especies = []
    for bruto in especies_brutas:
        (dex, nome, t1, t2, hab1, hab2, hab_h,
         hp, atk, defe, spa, spd, spe, golpes) = bruto
        guia = guias_por_dex.get(dex)
        if guia is None:
            sys.exit(f"Sem guia para a espécie #{dex} {nome}")
        tipos = [resolver_tipo(t1, tipos_por_nome)]
        t2v = resolver_tipo(t2, tipos_por_nome)
        if t2v != 18:  # T_NENHUM
            tipos.append(t2v)
        learnset = learn_moves[learn_offset[dex]:learn_offset[dex + 1]]
        especies.append({
            "dex": dex,
            "nome": nome,
            "tipos": tipos,
            "habilidades": [h for h in (hab1, hab2) if h],
            "habilidadeOculta": hab_h or None,
            "stats": [hp, atk, defe, spa, spd, spe],
            "golpesPrincipais": [g for g in golpes if g],
            "alturaDm": altura[dex],
            "pesoHg": peso[dex],
            "evolucao": restaurar_acentos(guia[1]),
            "sets": {
                "singles": converter_set(guia[2]),
                "duplas": converter_set(guia[3]),
            },
            "learnset": learnset,
        })

    especies.sort(key=lambda e: e["dex"])
    if [e["dex"] for e in especies] != list(range(1, 1026)):
        sys.exit("Dex das espécies não é 1..1025 contínuo")

    formas = []
    for bruto in formas_brutas:
        (dex, nome, t1, t2, hab1, hab2, hab_h,
         hp, atk, defe, spa, spd, spe, golpes, gen, desc,
         set_single, set_duplas) = bruto
        tipos = [resolver_tipo(t1, tipos_por_nome)]
        t2v = resolver_tipo(t2, tipos_por_nome)
        if t2v != 18:
            tipos.append(t2v)
        formas.append({
            "dex": dex,
            "nome": restaurar_acentos(nome),
            "tipos": tipos,
            "habilidades": [h for h in (hab1, hab2) if h],
            "habilidadeOculta": hab_h or None,
            "stats": [hp, atk, defe, spa, spd, spe],
            "golpesPrincipais": [g for g in golpes if g],
            "geracao": gen,
            "descricao": restaurar_acentos(desc),
            "sets": {
                "singles": converter_set(set_single),
                "duplas": converter_set(set_duplas),
            },
        })

    dados = {
        "versao": 1,
        "tipos": tipo_nomes,
        "efetividade": efetividade,
        # índice = id do golpe; null quando o id não é usado
        "golpes": [g if isinstance(g, str) else None for g in nome_golpe],
        "habilidadesDesc": {
            nome: restaurar_acentos(desc) for nome, desc in hab_descs
        },
        "especies": especies,
        "formas": formas,
    }

    saida = Path(args.saida).expanduser()
    saida.parent.mkdir(parents=True, exist_ok=True)
    texto = json.dumps(dados, ensure_ascii=False, separators=(",", ":"))
    saida.write_text(texto, encoding="utf-8")

    total_learn = sum(len(e["learnset"]) for e in especies)
    sem_learn = [e["dex"] for e in especies if not e["learnset"]]
    print(f"OK: {saida} ({len(texto.encode('utf-8'))} bytes)")
    print(f"  espécies: {len(especies)} | guias: {len(guias_brutos)} | "
          f"formas: {len(formas)}")
    print(f"  tipos: {len(tipo_nomes)} | efetividade: 18x18 | "
          f"golpes nomeados: {sum(1 for g in dados['golpes'] if g)}")
    print(f"  descrições de habilidade: {len(dados['habilidadesDesc'])}")
    print(f"  learnsets: {total_learn} golpes no total; "
          f"espécies sem learnset: {sem_learn if sem_learn else 'nenhuma'}")


if __name__ == "__main__":
    main()
