plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "br.com.crsoftware.frases"
    compileSdk = 34

    defaultConfig {
        applicationId = "br.com.crsoftware.frases"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "1.1"
    }

    signingConfigs {
        create("padrao") {
            storeFile = rootProject.file("keystore/frases-cr.keystore")
            storePassword = "frasescr"
            keyAlias = "frases"
            keyPassword = "frasescr"
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("padrao") }
        release {
            signingConfig = signingConfigs.getByName("padrao")
            isMinifyEnabled = false
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.24")
}
