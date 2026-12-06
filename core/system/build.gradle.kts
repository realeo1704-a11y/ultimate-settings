plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.ultimate.system"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    buildFeatures {
        aidl = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources.excludes += setOf("META-INF/AL2.0", "META-INF/LGPL2.1")
    }
}

dependencies {
    api(project(":core:model"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    testImplementation(libs.junit)
}
// AIDL emits its full command line into the generated Java header. On Windows the
// absolute paths contain backslashes, which the Java compiler treats as unicode
// escapes. Normalise only that generated header before javac runs.
tasks.matching { it.name.startsWith("compile") && it.name.endsWith("JavaWithJavac") }.configureEach {
    doFirst {
        val generated = layout.buildDirectory.dir("generated/aidl_source_output_dir").get().asFile
        if (generated.exists()) {
            generated.walkTopDown().filter { it.isFile && it.extension == "java" }.forEach { file ->
                val text = file.readText()
                val headerEnd = text.indexOf("*/")
                if (headerEnd > 0) {
                    val header = text.substring(0, headerEnd).replace('\\', '/')
                    file.writeText(header + text.substring(headerEnd))
                }
            }
        }
    }
}
