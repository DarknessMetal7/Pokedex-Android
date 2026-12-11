// Plugins declarados aqui e aplicados no módulo :app.
// Versões fixas para o CI ser reproduzível (Gradle 8.9 via setup-gradle).
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
