<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="110" alt="Ícone do Vinyl Player">

# Vinyl Player

**Um toca-discos virtual para Android, com vinil giratório, braço interativo e chiado em tempo real.**

![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Versão 2.3.0](https://img.shields.io/badge/vers%C3%A3o-2.3.0-orange)

### [⬇️ Baixar APK (v2.3.0)](https://github.com/saullinho/Vinyl-Player/raw/main/releases/VinylPlayer-v2.3.0.apk)

</div>

## Sumário

- [Telas](#telas)
- [Funcionalidades](#funcionalidades)
- [Instalação](#instalação)
- [Gestos](#gestos)
- [Permissões e privacidade](#permissões-e-privacidade)
- [Desenvolvimento](#desenvolvimento)

## Telas

| Toca-discos | Acompanhar outro player | Biblioteca |
|:---:|:---:|:---:|
| <img src="docs/screenshots/tema-preto-moderno.png" width="240" alt="Toca-discos no tema Preto moderno"> | <img src="docs/screenshots/modo-acompanhar.png" width="240" alt="Modo acompanhar com disco azul translúcido"> | <img src="docs/screenshots/biblioteca.png" width="240" alt="Biblioteca de músicas locais"> |

| Seletor de temas | Configurações |
|:---:|:---:|
| <img src="docs/screenshots/seletor-temas.png" width="240" alt="Painel de escolha de tema"> | <img src="docs/screenshots/configuracoes.png" width="240" alt="Painel de configurações"> |

**Modo paisagem**

<img src="docs/screenshots/paisagem.png" width="720" alt="Capa e disco lado a lado em modo paisagem">

**Relógio LED no Modo Foco**

<img src="docs/screenshots/relogio-led.png" width="720" alt="Relógio LED de matriz de pontos em tela cheia">

### Temas

| Madeira clássico | Retrô anos 70 | Branco minimalista |
|:---:|:---:|:---:|
| <img src="docs/screenshots/tema-madeira.png" width="220" alt="Tema Madeira clássico"> | <img src="docs/screenshots/tema-retro-70.png" width="220" alt="Tema Retrô anos 70 com disco dourado"> | <img src="docs/screenshots/tema-branco.png" width="220" alt="Tema Branco minimalista com disco vermelho"> |

| Painel E-ink | Painel E-ink Escuro |
|:---:|:---:|
| <img src="docs/screenshots/tema-eink-claro.png" width="220" alt="Tema Painel E-ink"> | <img src="docs/screenshots/tema-eink-escuro.png" width="220" alt="Tema Painel E-ink Escuro"> |

<sub>Telas renderizadas a partir do código do app, com músicas e artistas fictícios.</sub>

## Funcionalidades

### 🎵 Dois modos de uso

- **Player próprio:** toca os arquivos de áudio do aparelho (MP3, FLAC, WAV, M4A) em segundo plano, com controles na notificação e na tela de bloqueio, aleatório, repetir e volume.
- **Acompanhar outro player:** mostra capa, título e progresso do que toca no Spotify, YouTube Music e outros, e permite controlar a reprodução pelo toca-discos.

### 📚 Biblioteca

- Busca por título, artista ou álbum e filtro por pastas.
- Favoritos salvos e mini-barra da faixa atual.

### 💿 Toca-discos

- Giro a 33⅓ RPM, com inércia ao tocar e pausar.
- Chiado de vinil sintetizado em tempo real, com intensidade ajustável, nos dois modos.
- Troca de disco com animação **Virar página** ou **Deslizar**.

### 🎨 Personalização

- **6 temas:** Preto moderno, Madeira clássico, Retrô anos 70, Branco minimalista, Painel E-ink e Painel E-ink Escuro.
- **7 discos:** Clássico preto, Preto com rótulo claro, Vermelho translúcido, Azul translúcido, Picture disc, Branco marfim e Dourado metálico.
- **Rótulo central:** capa do álbum, rótulo claro clássico ou uma imagem da galeria.
- **Capas em HD:** busca uma versão melhor quando a capa do player externo tem baixa qualidade.

### 🕒 Modo Foco e relógio LED

- Tela cheia sem distrações, com a tela sempre ligada.
- Relógio de matriz de pontos 5×7, com posição, tamanho e cor livres, segundos, data e formato 12h/24h.
- Exibição de disco + relógio, só relógio ou só disco.
- Layout para celular em retrato, paisagem e tablet.

## Instalação

1. Baixe o [VinylPlayer-v2.3.0.apk](https://github.com/saullinho/Vinyl-Player/raw/main/releases/VinylPlayer-v2.3.0.apk) no celular (Android 7.0 ou superior).
2. Abra o arquivo e, se o Android pedir, permita a instalação de apps dessa fonte.
3. Abra o Vinyl Player e escolha o modo de uso.

> [!NOTE]
> Este APK é uma build de **debug**, para instalação direta. Se você já tem uma versão assinada com outra chave, desinstale-a antes.

<details>
<summary>Conferir a integridade do arquivo (SHA-256)</summary>

```
ab262a24eadbd096ff088125dea80ba94a5605c7e5005971853572ccfd859a49
```

</details>

## Gestos

| Gesto | Ação |
|---|---|
| Tocar no centro do disco | Pausa ou retoma |
| Arrastar o braço | Posiciona a agulha na faixa |
| Girar o disco com o dedo | Avança ou retrocede |
| Deslizar na horizontal (capa ou fundo) | Próxima faixa ou anterior |
| Toque duplo no fundo | Alterna entre disco e relógio |
| Arrastar o relógio | Muda a posição |
| Pinça no relógio | Muda o tamanho |
| Tocar na tela no Modo Foco | Mostra os controles por 3 segundos |

## Permissões e privacidade

| Permissão | Para quê |
|---|---|
| Música e áudio | Listar e tocar as músicas do aparelho |
| Notificações | Mostrar os controles de reprodução |
| Acesso às notificações | Ler e controlar a mídia de outros players (só no modo Acompanhar) |
| Internet | Buscar capas em alta definição |

Para encontrar capas em HD, o app pode enviar dados da faixa, como título, artista e álbum, às buscas públicas do iTunes e do Deezer.

## Desenvolvimento

**Tecnologias:** Kotlin, Jetpack Compose, Material 3, Media3/ExoPlayer, DataStore, Coil e Coroutines. Testes com JUnit e Robolectric.

### Estrutura

```
Vinyl-Player/
├── app/src/main/java/com/example/
│   ├── companion/    # Leitura e controle de players externos
│   ├── data/         # Biblioteca, capas em HD e preferências
│   ├── model/        # Temas, discos e preferências do usuário
│   ├── playback/     # Serviços de áudio e síntese do chiado
│   └── ui/           # Telas, componentes e tema visual
├── app/src/test/     # Testes unitários e de interface
├── docs/screenshots/ # Imagens deste README
└── releases/         # APK para download
```

### Compilar

Você precisa do **JDK 21** e do **Android SDK 36.1**.

```bash
git clone https://github.com/saullinho/Vinyl-Player.git
cd Vinyl-Player

# Só na primeira vez: cria a chave de debug local (não versionada)
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

./gradlew assembleDebug
```

O APK sai em `app/build/outputs/apk/debug/`. No Windows, use `gradlew.bat`.

Com pouca memória, reduza o uso do Gradle:

```bash
./gradlew assembleDebug "-Dorg.gradle.jvmargs=-Xmx1536m" "-Dorg.gradle.workers.max=1"
```

### Testar

```bash
./gradlew testDebugUnitTest
```

Para gerar de novo as imagens do README:

```bash
SCREENSHOTS_DIR="$PWD/docs/screenshots" ./gradlew testDebugUnitTest --tests '*ReadmeScreenshotsTest'
```
