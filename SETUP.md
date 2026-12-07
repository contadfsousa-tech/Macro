# Macro — Configuração (Android Studio ou pelo Celular)

Pacote configurado: `com.example.macro`
API mínima: Android 7.0+ (API 24) por causa do `dispatchGesture`.

## 1. Estrutura incluída neste pacote
- `app/src/main/java/com/example/macro/MacroService.kt` (contém `Tap`, `MacroService` e `MainActivity`)
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/xml/accessibility_config.xml`
- `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`
- `.github/workflows/build-apk.yml` (gera `app-debug.apk` automaticamente no GitHub Actions sem precisar de PC)

## 2. Gerar o APK pelo celular (sem PC)
1. Extraia o arquivo `.zip` no celular e envie os arquivos (incluindo `.github/workflows/build-apk.yml`) para um repositório no GitHub pelo navegador.
2. Abra a aba **Actions** no GitHub e execute/aguarde o workflow **Build Android APK**.
3. Baixe o artefato **macro-debug-apk** (`app-debug.apk`) e instale no Android.

## 3. Usar no dispositivo
1. Instale o app → Configurações > Acessibilidade > Macro → ativar.
2. Abra o app: **Gravar**, faça os toques em outro app, volte e **Parar gravação**.
3. **Reproduzir** repete os toques em loop.

## 4. Limitações
- Grava só toques simples (taps); swipes exigiriam outra abordagem.
- Coordenadas fixas: se o layout mudar, o macro erra.
- Android 7.0+ (API 24) por causa do `dispatchGesture`.
