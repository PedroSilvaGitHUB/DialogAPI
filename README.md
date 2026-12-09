# dialog-api

Telas de **dialog** do Paper (26.x) montadas como menus, com os cliques seguros por padrão. Funciona sozinha: só depende do `paper-api`.

### Por que usar essa api?

- **Um clique só por tela:** abrir a tela duas vezes e confirmar as duas, ou mandar o clique 10 vezes por pacote, faz a ação **uma** vez.
- **Uma tela viva por jogador:** abrir outra tela (de qualquer plugin) invalida a anterior; o clique atrasado dela não faz nada.
- **Clique sempre na main**, com o plugin ligado e o jogador online. Erro no botão vai para o log e não derruba nada.
- **Respostas conferidas:** texto cortado no tamanho e nas linhas, escolha só entre as opções, número dentro do intervalo. O cliente pode mandar qualquer coisa; a API não confia.
- **Limite por botão** (`ClickGuard`): um clique a cada X por jogador.
- **Sem textos próprios:** os avisos ("essa tela já fechou", "calma") são de quem liga a API, no idioma que quiser.

### Instalar

[JitPack](https://jitpack.io/#PedroSilvaGitHUB/DialogAPI):

```kotlin
repositories { maven("https://jitpack.io") }
dependencies {
    // no plugin que liga a API (embute):
    implementation("com.github.PedroSilvaGitHUB:DialogAPI:1.1.0")
    // nos outros plugins:
    compileOnly("com.github.PedroSilvaGitHUB:DialogAPI:1.1.0")
}
```

Como na InventoryAPI: **um** plugin embute e liga; os outros usam `compileOnly` e dependem dele (`depend` no `plugin.yml`). Se dois plugins embutirem cada um a sua cópia, cada cópia tem as suas sessões.

### Ligar

```java
@Override
public void onEnable() {
    DialogAPI.enable(this);
    DialogAPI.onReplaced(player -> player.sendMessage(Component.text("Essa tela já foi fechada.")));
    DialogAPI.onTooFast(player -> player.sendMessage(Component.text("Calma, espere um pouco.")));
    // opcional: quanto tempo os botões valem (padrão 5 minutos)
    DialogAPI.defaultLifetime(Duration.ofMinutes(5));
}
```

### Telas

Três tipos:

| Tipo | O que é |
|---|---|
| `DialogScreen.grid(title)` | botões em colunas e um botão de sair embaixo (também o do ESC). Sem botões vira um aviso. |
| `DialogScreen.confirm(title)` | sim (`yes`) e não (`no`), os dois obrigatórios. |
| `DialogScreen.notice(title)` | um botão só (`ok`). Sem ele, o OK do cliente que só fecha. |

```java
DialogScreen.grid(Component.text("Loja"))
    .text(Component.text("Escolha um item"))
    .item(espada, Component.text("Espada de ferro - 100 moedas"))
    .button(DialogButton.of(Component.text("Comprar"), click -> comprar(click.player())))
    .exit(DialogButton.close(Component.text("Sair")).build())
    .columns(2)
    .open(plugin, player);
```

Ajustes: `columns`, `canCloseWithEscape` (padrão sim), `pause`, `afterAction` (padrão `CLOSE`; use `WAIT_FOR_RESPONSE` em telas que abrem outra no clique, como páginas), `lifetime`, `externalTitle`. O que a API não cobre do corpo entra cru por `body(DialogBody)`.

`open` tem que ser chamado na main, com a API ligada e o jogador online. Ele devolve a `DialogSession` daquela abertura (`isLive()` diz se ela ainda vale).

### Botões

```java
private static final ClickGuard UM_POR_SEGUNDO = ClickGuard.cooldown(Duration.ofSeconds(1)); // UM campo, reusado

DialogButton.action(Component.text("Fundir"))
    .tooltip(Component.text("Junta as runas"))
    .width(120)
    .guard(UM_POR_SEGUNDO)
    .onClick(click -> fundir(click.player()))
    .build();

DialogButton.close(Component.text("Voltar"))
    .onClick(click -> abrirMenuPrincipal(click.player()))
    .build();
```

- `action`: responde a tela. Lê as caixas, passa pelo limite e avisa (`onReplaced`) se a tela já tinha sido trocada.
- `close`: fecha ou volta. Não lê as caixas, não gasta o limite e fica calado se a tela já tinha sido trocada.
- **Navegar** (página, voltar, refazer a tela com o estado novo) = abrir a próxima tela dentro do clique.
- Tela trocada ou fechada pelo jogador sair **não chama nenhum botão**: nunca deixe uma devolução ou destrava dependendo de um botão de fechar rodar.

### Texto que clica

Para telas desenhadas com glifos (painel, lista, setas), qualquer pedaço do texto do corpo vira um botão:

```java
DialogScreen screen = DialogScreen.grid(titulo).afterAction(DialogBase.DialogAfterAction.NONE);
ClickEvent descer = screen.link(DialogButton.of(Component.text("Descer"), click -> abrir(click.player(), pagina + 1)));
screen.text(Component.text("▼").clickEvent(descer), 300).open(plugin, player);
```

O clique passa pelo mesmo caminho dos botões (uma vez, na main, só o dono). O evento só vale na tela que o criou.

### Caixas

```java
DialogScreen.confirm(Component.text("Punir " + alvo.getName()))
    .input(new TextInput("motivo", Component.text("Motivo"), 64))
    .input(new ToggleInput("silencioso", Component.text("Silencioso"), false))
    .input(new ChoiceInput("tipo", Component.text("Tipo"), opcoes, "mute"))
    .input(new NumberInput("horas", Component.text("Horas"), 1, 72, 1f, 1))
    .yes(DialogButton.of(Component.text("Aplicar"), click -> {
        DialogAnswer answer = click.answer();
        punir(alvo, answer.choice("tipo"), answer.text("motivo"), answer.number("horas"), answer.toggle("silencioso"));
    }))
    .no(DialogButton.close(Component.text("Cancelar")).build())
    .open(plugin, player);
```

Ids das caixas: letras, números e `_`, sem repetir na mesma tela. Resposta que falta ou não vale volta o valor inicial da caixa.

### Bedrock

O Geyser mostra dialog como formulário, com limites: ícones (`<sprite>`), largura e colunas podem não aparecer igual. Teste as telas importantes nas duas versões.

### Build

```powershell
./gradlew.bat build
```

Java 25, Paper `26.3`.
