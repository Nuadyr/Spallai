plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "io.github.nuadyr.spallai"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "io.github.nuadyr.spallai"
        minSdk = 35; targetSdk = 37; versionCode = 1; versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    val ks = System.getenv("KS_FILE")
    if (!ks.isNullOrBlank()) {
        val pass = System.getenv("KS_PASS")
        require(!pass.isNullOrBlank()) { "KS_PASS must be set when KS_FILE is set" }
        val alias = System.getenv("KS_ALIAS")?.takeIf { it.isNotBlank() } ?: "release"
        signingConfigs.create("ci") {
            storeFile = file(ks)
            storePassword = pass
            keyAlias = alias
            keyPassword = pass
        }
    }
    buildTypes.getByName("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        signingConfig = signingConfigs.findByName("ci") ?: signingConfigs.getByName("debug")
    }
    lint {
        // No lint baseline or suppressed rule set: every enabled issue is blocking.
        abortOnError = true
        checkReleaseBuilds = true
        checkDependencies = true
        checkTestSources = true
        warningsAsErrors = true
    }
    buildFeatures { compose = true }
    // This AndroidX library is used as shipped, so there is nothing to strip.
    packaging.jniLibs.keepDebugSymbols.add("**/libandroidx.graphics.path.so")
}
kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
        extraWarnings.set(true)
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(bom); androidTestImplementation(bom)
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.12.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
