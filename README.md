# FotoFlip

Aplicativo Android que organiza a galeria com a mecânica de deslizar: **direita = manter**, **esquerda = descartar**.
As fotos descartadas **não são apagadas**: vão para a **lixeira oficial do Android** e podem ser restauradas.

> Prioridade absoluta do projeto: preservar as fotos do usuário e permitir reverter qualquer decisão.

## O que o app faz

| Tela | O que tem |
|---|---|
| **Início** | Logo, apresentação e botão Começar/Continuar |
| **Organizar** | Uma foto por vez, gestos e botões (Descartar / Desfazer / Manter), indicação verde/vermelha, contador de fotos restantes e barra de progresso |
| **Lixeira** | Aba **Na fila** (descartadas ainda na galeria) e aba **Na lixeira** (já no lixo do Android, com dias restantes quando o sistema informa); restaurar e desfazer descarte |
| **Estatísticas** | Mantidas, descartadas, restantes, na fila, na lixeira e % analisado |
| **Ajustes** | Ordem das fotos, tema (escuro/claro/sistema), vibração, gerenciar acesso, reiniciar progresso |

O progresso é lembrado: ao reabrir, a pilha continua na primeira foto ainda não analisada.

## Como o descarte funciona (e por quê)

1. Deslizar para a esquerda **não mexe no arquivo**. A foto entra na **fila de descarte** do app.
2. Quando o usuário quiser, toca em **Enviar à lixeira**. O app pede ao Android (`MediaStore.createTrashRequest`) para mover **todas as fotos da fila de uma vez**. O sistema mostra **uma única** janela de autorização, em vez de interromper cada deslize.
3. Na aba **Na lixeira**, `MediaStore.createTrashRequest(..., false)` restaura as fotos selecionadas.
4. O app **nunca esvazia a lixeira** e **não tem função de exclusão permanente**. O Android apaga sozinho depois do prazo dele.

## Limitações das APIs do Android (e soluções adotadas)

- **Lixeira do sistema só existe no Android 11+ (API 30).** Em versões anteriores não há lixeira oficial; criar uma lixeira própria exigiria copiar/mover arquivos, o que contraria a prioridade de nunca arriscar as fotos. Por isso `minSdk = 30`.
- **Prazo de 30 dias:** é controlado pelo Android e pode variar por aparelho/fabricante. O app não promete prazo fixo: mostra os dias restantes apenas quando o sistema informa (`DATE_EXPIRES`).
- **Autorização:** o Android exige confirmação do usuário para mover fotos de outros apps para a lixeira. Solução: lote único. Cada pedido tem no máximo 500 fotos (pedidos enormes podem estourar o limite de dados entre processos); se houver mais, o app avisa quantas ainda restam na fila.
- **Acesso parcial (Android 14+):** se o usuário liberar só algumas fotos, o app trabalha apenas com elas e mostra um aviso com atalho para liberar mais.
- **Visibilidade da lixeira:** a aba "Na lixeira" mostra o que o Android permite ao app enxergar. Fotos enviadas para a lixeira por outros apps podem não aparecer.
- **Reconciliação:** se o app for encerrado enquanto a janela do sistema está aberta, na próxima abertura ele confere a lixeira do Android e corrige o estado das fotos.

## Tecnologias

Kotlin · Jetpack Compose (Material 3) · MediaStore · ViewModel (MVVM) · DataStore (preferências) · SQLite (decisões por foto) · Coil (miniaturas).
O app **não tem a permissão de internet** e não envia nada para fora do aparelho.

## Estrutura

```
app/src/main/java/com/fotoflip/app/
├── MainActivity.kt, FotoFlipApp.kt     # entrada, navegação e permissões
├── data/                               # MediaStore, SQLite, DataStore, permissões
└── ui/
    ├── MainViewModel.kt                # regras: decisões, desfazer, lixeira em lote
    ├── components/SwipeDeck.kt         # pilha de cartas com gestos
    ├── screens/                        # Início, Organizar, Lixeira, Estatísticas, Ajustes
    └── theme/                          # cores da identidade (roxo, vermelho, verde, cinza-escuro)
.github/workflows/                      # android.yml (APK de teste) e release.yml (APK assinado)
```

## Compilar

- **GitHub Actions (recomendado):** siga o `TUTORIAL_GITHUB_ACTIONS.md`.
- **Android Studio:** abra a pasta do projeto e rode o módulo `app` (JDK 17).
- **Terminal:** `./gradlew assembleDebug` (APK em `app/build/outputs/apk/debug/`).

## Fora da primeira versão

Vídeos, fotos duplicadas, filtros por data/tamanho, estatísticas detalhadas e seleção de álbuns (item 8 da especificação).
Os textos da interface estão em português do Brasil direto no código; para traduzir, mova-os para `strings.xml`.
