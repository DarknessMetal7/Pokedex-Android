plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "br.com.darknessmetal7.pokedex"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.darknessmetal7.pokedex"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
    }

    buildTypes {
        release {
            // Sem assinatura de release por enquanto: o CI gera o APK debug.
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    testImplementation("junit:junit:4.13.2")
}

// Logo Team Darkness Metal (intro desenvolvedora): os binarios da logo
// e do riff ficam no repo em base64 (texto, tools/logo/*.b64) e sao
// decodificados aqui, na configuracao do Gradle, antes de qualquer
// tarefa de recursos -- assim o CI e o build local geram o
// R.drawable.logo_team_darkness_metal e o R.raw.logo_team_riff sem
// precisar de passo extra no workflow. Sha256 conferido sempre.
run {
    val arquivosLogo = listOf(
        Triple(
            "../tools/logo/logo_team_darkness_metal.webp.b64",
            "src/main/res/drawable-nodpi/logo_team_darkness_metal.webp",
            "50787af80b346406e0f6c95a2e309bcb025b1c19249e5a2057db27d7cb56bafe"
        ),
        Triple(
            "../tools/logo/logo_team_riff.wav.b64",
            "src/main/res/raw/logo_team_riff.wav",
            "893758fb96cf6e2acb9a083e91fb47c62ba0ac3851606ac1a3f036d33e43ffba"
        )
    )
    for ((origem, destino, shaEsperado) in arquivosLogo) {
        val arquivoB64 = file(origem)
        require(arquivoB64.isFile) { "Falta o base64 da logo: $origem" }
        val bytes = java.util.Base64.getMimeDecoder().decode(arquivoB64.readText())
        val sha = java.security.MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it) }
        require(sha == shaEsperado) { "sha256 da logo nao confere: $destino" }
        val alvo = file(destino)
        if (!alvo.isFile || !alvo.readBytes().contentEquals(bytes)) {
            alvo.parentFile.mkdirs()
            alvo.writeBytes(bytes)
        }
    }
}
