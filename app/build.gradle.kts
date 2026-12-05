plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "x"
    compileSdk = 34
    defaultConfig {
        applicationId = "x.l"
        minSdk = 26
        targetSdk = 34
        // номер сборки из GitHub: каждая новая версия ставится поверх старой
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.$versionCode"
    }
    signingConfigs {
        // постоянный ключ (k.txt -> k.p12 в сборке): подпись одна и та же всегда
        create("r") {
            storeFile = file("k.p12")
            storePassword = "android"
            keyAlias = "k"
            keyPassword = "android"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("r")
        }
    }
    // короткие пути: app/k (код), app/r (ресурсы)
    sourceSets["main"].apply {
        manifest.srcFile("AndroidManifest.xml")
        java.srcDirs("k")
        res.srcDirs("r")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
