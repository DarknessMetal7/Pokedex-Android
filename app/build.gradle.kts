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
    implementation("androidx.compose.animation:animation-core")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    testImplementation("junit:junit:4.13.2")
}

// Diagnostico temporario de CI: ecoa a causa da falha como
// anotacao do GitHub Actions (remover depois de verde).
gradle.buildFinished {
    var causa: Throwable? = failure
    while (causa != null) {
        println("::error::BUILD FALHOU: " + causa.message)
        causa = causa.cause
    }
    if (failure != null) {
        val casa = File(System.getProperty("user.home"))
        val candidatos = listOf(
            File(casa, ".gradle/daemon"),
            File(casa, ".kotlin/daemon")
        ).flatMap { dir ->
            dir.walkTopDown().filter { it.isFile && it.name.endsWith(".log") }.toList()
        }.sortedByDescending { it.lastModified() }.take(3)
        for (arquivo in candidatos) {
            try {
                arquivo.readLines()
                    .filter { linha ->
                        linha.contains("error:") || linha.trimStart().startsWith("e: ")
                    }
                    .take(40)
                    .forEach { linha ->
                        println("::error::LOG " + arquivo.name + ": " + linha.take(600))
                    }
            } catch (t: Throwable) {
                println("::error::LOG ilegivel " + arquivo.name + ": " + t.message)
            }
        }
    }
}
