COMPOSTOS POLARES — Projeto Android Kotlin
1. Extrair o ZIP e abrir a pasta no Android Studio.
2. Usar JDK 17 e instalar Android SDK 35 através do SDK Manager.
3. Sincronizar Gradle (requer Internet na primeira vez). Se necessário, usar Gradle 8.9 instalado localmente ou gerar o wrapper com gradle wrapper --gradle-version 8.9.
4. Build > Generate App Bundles or APKs > Generate APKs (ou executar gradle assembleDebug).
5. O APK debug encontra-se em app/build/outputs/apk/debug/app-debug.apk.
Projeto sem dependências de execução externas. Dados locais, eliminados se a aplicação for desinstalada ou os dados forem limpos. Não inclui limites de segurança alimentar. Não compilado nem testado neste ambiente.
