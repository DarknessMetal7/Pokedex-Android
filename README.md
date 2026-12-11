# Pokédex Android

**By DarknessMetal7**

Pokédex Nacional completa para Android (Gens 1–9), em português
brasileiro, tema escuro preto + roxo e **100% offline**: dados e
sprites vão embutidos no APK, sem permissão de internet.

> **Status:** primeira versão. O APK debug é gerado pelo GitHub
> Actions, mas o app **ainda não foi testado no Redmi 13C** do autor.
> Instale, teste e anote qualquer problema para a próxima versão.

## O que o app faz

- Busca por nome ou número (ex.: `Pikachu`, `umbreon`, `25`), com
  filtro por geração (1–9) e por tipo, em lista ou grade.
- 1.025 espécies com sprite, tipos coloridos e selo **“Só de
  vitrine”** para Gen 8/9 (não existem nos jogos de Nintendo 3DS).
- Detalhes de cada Pokémon: sprite grande, geração, altura/peso,
  habilidades normal/oculta com descrição em pt-BR, stats base com
  barras e total, fraquezas/resistências/imunidades, linha de
  evolução, formas da espécie, golpes principais, **learnset
  completo pesquisável** e melhores combinações para **Singles** e
  **Duplas/VGC**, marcadas como **“Sugestão”** ou **“Consagrado”**.
- 297 formas regionais/alternativas (Alola, Galar, Hisui, Paldea,
  Mega, Gigantamax etc.) com tipos, habilidades, stats, descrição e
  sets; formas de geração posterior ao 3DS também levam o selo
  “Só de vitrine”. O sprite mostrado na forma é o da espécie base.
- Tela Sobre com banner, autor, fontes dos dados e avisos.

É **só consulta**: o app não edita saves, não injeta nada e não
acessa a rede.

## Como baixar e instalar o APK (debug)

1. Abra a aba **Actions** do repositório no GitHub.
2. Entre na execução mais recente do workflow **“Build APK debug”**
   (verde = sucesso).
3. Baixe o artefato **`Pokedex-Android-debug`** e descompacte o
   `Pokedex-Android-debug.apk`.
4. No celular, abra o APK e permita a instalação manual quando o
   Android pedir (“instalar apps desconhecidos” para o app que você
   usou para abrir o arquivo, ex.: navegador ou gerenciador de
   arquivos). Isso é normal para APK fora da Play Store.
5. Abra a **Pokédex Android** e teste: busca, filtros, lista/grade,
   detalhes, formas, learnset e tela Sobre.

O APK é assinado com a **assinatura debug** padrão do Android
(gerada automaticamente pelo Gradle): serve para instalar e testar
no seu aparelho, mas não é uma versão de loja. Se um dia houver
versão assinada de release, será preciso desinstalar a debug antes
de instalar a outra (assinaturas diferentes).

## Dados e sprites embutidos

- `app/src/main/assets/pokedex.json` (~1 MB): espécies, guias
  (evolução + sets), formas, altura/peso, learnsets, nomes de golpes,
  descrições de habilidades e tabela de efetividade.
- `app/src/main/assets/sprites.zip` (~1,2 MB): 1.025 sprites PNG
  96×96 (`sprites/0001.png` … `sprites/1025.png`), copiado do
  projeto Pokédex 3DS Edition e lido em tempo de execução com cache
  em memória. Nenhum sprite é baixado.
- Banner e ícone reaproveitados da arte da Pokédex 3DS Edition
  (`banner.png` na tela Sobre; `icon.png` adaptado para ícone
  adaptativo/launcher).

### Proveniência

Os dados foram reaproveitados — sem recriar do zero — dos projetos
irmãos **Pokédex 3DS Edition** e **Pokémon Comparator**:

- `pokedex.c`: 1.025 espécies, tipos, habilidades, stats e golpes
  principais (dados oficiais dos jogos via PokéAPI, conferidos
  contra a Pokédex oficial, Serebii e Pokémon Database).
- `guias.c`: evolução em pt-BR e sets Singles/Duplas com a marca
  sugestão/consagrado.
- `formas.c`: 297 formas com geração, descrição e sets.
- `dados_extra.c` (Comparator): altura, peso e learnsets completos
  (48.036 golpes no total) com nomes dos golpes.
- `habilidades_desc.h` (Comparator): descrições de habilidades em
  pt-BR (286 descrições; algumas habilidades recentes ainda não têm
  descrição e o app avisa isso na tela).

O script **`tools/converter_dados.py`** lê essas tabelas C com um
parser próprio de inicializadores (não regex frágil) e regenera o
`pokedex.json`, validando as contagens (1.025 espécies, 1.025 guias,
297 formas, learnsets presentes). Para regenerar:

```bash
python3 tools/converter_dados.py --workspace ~/workspace
```

(ajuste `--workspace` para a pasta que contém `pokedex-3ds-edition/`
e `pokemon-comparator/`.)

### Limitações conhecidas dos dados

- As strings das fontes são ASCII (sem acentos, limitação da fonte
  do 3DS). O conversor restaura acentos só em palavras pt-BR
  conhecidas e seguras; algum texto pode continuar sem acento.
- Nomes de Pokémon, golpes, habilidades, itens e natures ficam em
  inglês, como nos jogos.
- Sets “Sugestão” foram gerados a partir dos dados oficiais
  (tipos/stats/habilidades/learnset): leia como sugestão, não como
  set consagrado de torneio.
- Formas não têm sprite próprio ainda (mostra o da espécie base).
- 5 Mega de evento não têm habilidade registrada nos dados oficiais;
  o app mostra o aviso em vez de inventar uma.

## Tecnologia

- Kotlin + Jetpack Compose (Material 3), single-module/single-activity.
- `minSdk 26`, `compileSdk/targetSdk 35`, JVM 17.
- AGP 8.7.3, Kotlin 2.0.21 (plugin Compose), Compose BOM 2024.12.01,
  activity-compose 1.9.3. Package `br.com.darknessmetal7.pokedex`.
- Sem wrapper jar no repositório: o CI usa Gradle 8.9 via
  `gradle/actions/setup-gradle` e roda
  `gradle testDebugUnitTest assembleDebug`.
- Parser JSON próprio em Kotlin puro (testável na JVM), sem
  dependência de rede nem de bibliotecas de imagem.

## Estrutura

```
app/src/main/java/br/com/darknessmetal7/pokedex/
  MainActivity.kt        navegação e estados de carga/erro
  model/Modelos.kt       espécies, formas, sets, filtros, efetividade
  data/JsonParser.kt     parser JSON puro
  data/PokedexRepository.kt  leitura do pokedex.json embutido
  data/SpriteStore.kt    sprites do sprites.zip com cache
  ui/TelaInicial.kt      busca, filtros, lista/grade
  ui/TelaDetalhe.kt      detalhes da espécie e da forma
  ui/TelaSobre.kt        banner, autor, fontes e avisos
  ui/Componentes.kt      chips de tipo, selo vitrine, stats, sets
  ui/theme/Tema.kt       tema preto + roxo e cores dos tipos
tools/converter_dados.py regenera assets/pokedex.json das fontes C
```

## Próximos testes (Redmi 13C)

1. Instalar o APK debug e abrir o app (tempo de abertura e carga).
2. Rolar a lista/grade até o fim (1.025 itens) e conferir os sprites.
3. Buscar por nome/número e usar os filtros de geração e tipo.
4. Abrir espécies de Gen 1, 7, 8 e 9 (conferir o selo “Só de
   vitrine”), formas (ex.: Charizard Mega X, Rattata de Alola) e o
   learnset pesquisável de um Pokémon com muitos golpes.
5. Girar a tela e usar o botão voltar em cada tela.
6. Conferir a tela Sobre (banner e autor).

## Aviso

Projeto de fã, sem afiliação com Nintendo, Game Freak ou The
Pokémon Company. Pokémon e os nomes relacionados pertencem aos seus
respectivos donos.
