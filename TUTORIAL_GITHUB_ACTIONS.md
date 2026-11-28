# Tutorial: gerar o APK do FotoFlip com o GitHub Actions

O GitHub Actions é um "computador na nuvem" do GitHub que compila o app para você. Você envia o código, ele monta o APK e deixa para baixar. Não precisa instalar Android Studio.

**Importante (leia antes):** eu não consegui compilar este projeto aqui, porque este ambiente não tem o Android SDK. O código passou por uma checagem de sintaxe e eu o revisei à mão, mas o primeiro build real acontece no GitHub. Se der erro, veja a **Parte 4** e me mande o log: costuma ser uma correção pequena.

---

## Parte 1: gerar o APK de teste (obrigatória)

### 1. Criar o repositório

1. Entre em <https://github.com> e crie uma conta (ou faça login).
2. Clique no **+** no canto superior direito e escolha **New repository**.
3. Em **Repository name**, digite `FotoFlip`.
4. Escolha **Private** (só você vê) ou **Public**.
5. **Não marque** "Add a README file" nem ".gitignore". O repositório precisa começar vazio.
6. Clique em **Create repository**.

### 2. Enviar os arquivos

Extraia o `FotoFlip.zip`. Dentro da pasta `FotoFlip` você verá `app`, `gradle`, `gradlew`, `build.gradle.kts` e outras. **Existe também uma pasta oculta chamada `.github`**: ela contém os workflows e **precisa ser enviada**.

> Para ver arquivos ocultos: no Windows, aba **Exibir > Itens ocultos**; no macOS, **Cmd + Shift + .**; no Linux, **Ctrl + H**.

Escolha **uma** das opções:

**Opção A: pelo navegador (mais simples)**

1. Na página do repositório vazio, clique em **uploading an existing file**.
2. Abra a pasta `FotoFlip` no seu computador, selecione **todo o conteúdo** (inclusive `.github`, `.gitignore` e `gradlew`) e arraste para a página. Envie o *conteúdo* da pasta, não a pasta `FotoFlip` em si.
3. Espere o envio terminar, escreva `Primeira versão` em **Commit changes** e clique em **Commit changes**.

**Opção B: pelo terminal (com o Git instalado)**

```bash
cd FotoFlip
git init
git add .
git commit -m "Primeira versão"
git branch -M main
git remote add origin https://github.com/SEU_USUARIO/FotoFlip.git
git push -u origin main
```

(Troque `SEU_USUARIO` pelo seu nome de usuário do GitHub. Na hora da senha, o GitHub pede um *token de acesso pessoal* ou o login pelo navegador.)

**Conferência:** na página do repositório devem aparecer as pastas `.github`, `app` e `gradle` e os arquivos `gradlew`, `build.gradle.kts`, `README.md` e este tutorial. Abra `.github/workflows`: deve haver `android.yml` e `release.yml`.

> Se a pasta `.github` não foi enviada: clique em **Add file > Create new file**, digite `.github/workflows/android.yml` como nome (as barras criam as pastas) e cole o conteúdo do arquivo `android.yml` do zip.

### 3. Rodar a compilação

1. Abra a aba **Actions** do repositório.
2. Se aparecer um aviso pedindo para habilitar os workflows, clique em **I understand my workflows, go ahead and enable them**.
3. O workflow **Build APK (debug)** começa sozinho a cada envio de código para a branch `main` (ou `master`). Se não começou, clique em **Build APK (debug)** na lateral esquerda, depois em **Run workflow** e confirme.
4. Clique na execução que apareceu. Um círculo amarelo significa "rodando", um ✔ verde significa "deu certo" e um ✖ vermelho significa "falhou". O primeiro build leva de 5 a 10 minutos; os próximos são mais rápidos.

### 4. Baixar o APK

1. Com a execução verde aberta, role até a seção **Artifacts**, no fim da página.
2. Clique em **FotoFlip-debug-apk**. Baixa um `.zip`.
3. Extraia o zip. Dentro está o **`app-debug.apk`**.

### 5. Instalar no celular

1. Passe o `app-debug.apk` para o celular (cabo USB, Google Drive, WhatsApp para você mesmo etc.). Você também pode baixar o zip direto pelo navegador do celular.
2. Toque no arquivo. O Android vai pedir para permitir a instalação de apps desta origem: libere para o app que você está usando (Arquivos, Chrome etc.).
3. Se aparecer um aviso do **Play Protect**, escolha **Instalar mesmo assim**: é normal para apps que não vêm da Play Store.
4. Abra o FotoFlip, toque em **Começar** e permita o acesso às fotos.

O app precisa do **Android 11 ou superior**, porque é a primeira versão com lixeira oficial do sistema.

### 6. Teste com segurança

Os testes de descarte mexem na lixeira do seu celular de verdade. Se quiser testar sem risco, use um celular de teste ou poucas fotos que você não se importa de perder. Lembre que o descarte é reversível: **Lixeira > Na lixeira > selecionar > Restaurar**.

---

## Parte 2: APK assinado (opcional)

O APK de teste (debug) já instala e funciona. Um APK **assinado com a sua chave** serve para distribuir e atualizar o app sempre com a mesma identidade. Se você só quer testar, pode pular esta parte.

### 1. Criar a chave de assinatura (uma vez só)

Com o Java (JDK 17 ou superior) instalado, rode no terminal:

```bash
keytool -genkeypair -v -keystore fotoflip-release.jks -alias fotoflip \
  -keyalg RSA -keysize 2048 -validity 10000
```

Ele pergunta uma senha (anote!) e alguns dados (nome etc.; pode deixar em branco). Será criado o arquivo `fotoflip-release.jks`.

> **Guarde esse arquivo e a senha em lugar seguro, fora do GitHub.** Se perder, você não consegue mais publicar atualizações assinadas pela mesma chave. Nunca envie o `.jks` para o repositório (o `.gitignore` já bloqueia).

Prefere interface gráfica? No Android Studio: **Build > Generate Signed App Bundle / APK > Create new...** gera o mesmo arquivo.

### 2. Converter a chave para texto (Base64)

O GitHub guarda segredos como texto. Converta o arquivo:

- **macOS:** `base64 -i fotoflip-release.jks | pbcopy`
- **Linux:** `base64 -w0 fotoflip-release.jks` (copie a saída)
- **Windows (PowerShell):** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("fotoflip-release.jks")) | Set-Clipboard`

### 3. Cadastrar os 4 Secrets

No repositório: **Settings > Secrets and variables > Actions > New repository secret**. Crie estes quatro (os nomes têm que ser exatamente estes):

| Nome | Valor |
|---|---|
| `KEYSTORE_BASE64` | o texto Base64 do passo anterior |
| `KEYSTORE_PASSWORD` | a senha do arquivo `.jks` |
| `KEY_ALIAS` | `fotoflip` (o valor de `-alias`) |
| `KEY_PASSWORD` | a senha da chave (se você só digitou uma senha, é a mesma) |

### 4. Gerar o APK assinado

**Jeito 1 (manual):** aba **Actions > Release APK (assinado) > Run workflow**. Ao terminar, baixe o APK em **Artifacts > FotoFlip-release-apk**.

**Jeito 2 (com versão publicada):** crie uma *tag* e envie. O workflow compila e anexa o APK na página **Releases** do repositório:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Para a próxima versão, aumente `versionCode` e `versionName` em `app/build.gradle.kts` e use outra tag (`v1.1.0`).

---

## Parte 3: atualizar o app depois

Sempre que você alterar qualquer arquivo no GitHub (pelo botão de lápis no navegador, ou com `git push`), o workflow roda sozinho e gera um novo APK em **Actions**.

---

## Parte 4: se algo der errado

**O build falhou (✖ vermelho).**
Abra a execução, clique no passo marcado em vermelho (normalmente **Compilar o APK de debug**) e copie as últimas 40 a 60 linhas do log, procurando linhas com `e: ` ou `error:`. Me mande esse trecho que eu corrijo o código.

**A aba Actions não mostra nenhum workflow.**
O arquivo precisa estar exatamente em `.github/workflows/android.yml` (a pasta começa com ponto). Veja a conferência da Parte 1, passo 2.

**`Permission denied` no `gradlew`.**
O workflow já executa `chmod +x gradlew`. Se você rodar no terminal local no macOS/Linux, use `chmod +x gradlew` uma vez.

**`Could not resolve ...` ou `Connection reset`.**
Falha passageira de rede. Na execução, clique em **Re-run all jobs**.

**`OutOfMemoryError` / o build trava.**
Em `gradle.properties`, reduza `-Xmx3072m` para `-Xmx2048m`.

**"App não instalado" no celular.**
Se você já instalou antes uma versão assinada com outra chave (por exemplo, trocou entre debug e release), desinstale o FotoFlip e instale de novo.

**O app abre mas não mostra fotos.**
Confira se você permitiu o acesso às fotos (Ajustes > Gerenciar acesso). Em emuladores, a galeria costuma estar vazia: adicione fotos antes.

**Aparece "Acesso parcial".**
No Android 14+ você liberou só algumas fotos. Toque em **Liberar mais** para escolher outras ou dar acesso a todas.
