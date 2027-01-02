plugins {
    // The build every app of the family shares: SDK levels, Compose, ABI splits, APK names, signing and R8.
    id("io.aravind9643.android-app") version "1.1.0"
    alias(core.plugins.roborazzi)
}

coreApp {
    fileName = "Freezer" // Freezer-<version>-<abi>.apk
    keyAlias = "freezer"
}

android {
    namespace = "io.aravind9643.freezer"

    defaultConfig {
        applicationId = "io.aravind9643.freezer"
        versionCode = 1
        versionName = "1.0.0"
    }

    dependenciesInfo { includeInApk = false }

    testOptions {
        unitTests.all {
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.maxParallelForks = 2
            it.maxHeapSize = "2g"
        }
    }
}

kotlin {
    compilerOptions {
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
        )
    }
}

dependencies {
    implementation(core.core.ui)
    implementation(core.core.update)
    implementation(core.core.format)
    implementation(core.core.lock)
    implementation(core.androidx.core.ktx)
    implementation(core.androidx.core.splashscreen)
    implementation(core.androidx.activity.compose)
    implementation(core.androidx.lifecycle.runtime.compose)
    implementation(core.androidx.lifecycle.viewmodel.compose)
    implementation(core.androidx.navigation.compose)
    implementation(platform(core.compose.bom))
    implementation(core.compose.ui)
    implementation(core.compose.material3)
    implementation(core.compose.material.icons.extended)
    implementation(core.kotlinx.coroutines.android)
    implementation(core.shizuku.api)
    implementation(core.shizuku.provider)
    debugImplementation(core.compose.ui.tooling)
    debugImplementation(core.compose.ui.test.manifest)

    testImplementation(core.junit)
    testImplementation(core.robolectric)
    testImplementation(core.roborazzi)
    testImplementation(core.roborazzi.compose)
    testImplementation(platform(core.compose.bom))
    testImplementation(core.compose.ui.test.junit4)
}
