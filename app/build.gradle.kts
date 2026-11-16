import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

// Chave de assinatura do APK da feira: fica FORA do git (keystore.properties + .jks).
val keystoreProps = Properties().apply {
  val f = rootProject.file("keystore.properties")
  if (f.exists()) f.inputStream().use { load(it) }
}

android {
  namespace = "br.com.jemtech.ceicontrol"
  compileSdk = 36
  defaultConfig {
    applicationId = "br.com.jemtech.ceicontrol"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
  }

  signingConfigs {
    if (keystoreProps.isNotEmpty()) {
      create("feira") {
        storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
        storePassword = keystoreProps.getProperty("storePassword")
        keyAlias = keystoreProps.getProperty("keyAlias")
        keyPassword = keystoreProps.getProperty("keyPassword")
      }
    }
  }

  buildTypes {
    // debug: API rodando no PC. Com o celular no USB, `adb reverse tcp:3333 tcp:3333`
    // faz o "localhost:3333" do celular chegar no PC. HTTP liberado só aqui (src/debug).
    debug {
      applicationIdSuffix = ".dev"
      buildConfigField("String", "API_URL", "\"http://localhost:3333/api/v1/\"")
      resValue("string", "app_name", "CEIControl (dev)")
    }
    // release: API de produção no Railway, só HTTPS. É o APK da feira.
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      buildConfigField("String", "API_URL", "\"https://ceicontrol-node-production.up.railway.app/api/v1/\"")
      resValue("string", "app_name", "CEIControl")
      signingConfigs.findByName("feira")?.let { signingConfig = it }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
    resValues = true
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(21) // JDK 21 já instalado no PC; o app continua compilando para Java 17
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Rede: HTTP + JSON
  implementation(libs.okhttp)
  implementation(libs.kotlinx.serialization.json)

  // Local tests: jUnit, coroutines
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}
