plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.protobuf")
}
android {
    namespace = "org.ppsspp.ppsspp"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.gta.stories.collection"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    flavorDimensions += "game"
    productFlavors {
        create("lcs") { dimension = "game"; applicationId = "com.gta.stories.lcs"; manifestPlaceholders["appLabel"] = "GTA Stories Collection"; buildConfigField("boolean", "IS_DUO", "true"); buildConfigField("boolean", "IS_COD", "false"); buildConfigField("boolean", "IS_GHOST", "false") }
        create("vcs") { dimension = "game"; applicationId = "com.gta.stories.vcs"; manifestPlaceholders["appLabel"] = "GTA Stories Collection"; buildConfigField("boolean", "IS_DUO", "true"); buildConfigField("boolean", "IS_COD", "false"); buildConfigField("boolean", "IS_GHOST", "false") }
        create("sindacco") { dimension = "game"; applicationId = "com.gta.stories.sindacco"; manifestPlaceholders["appLabel"] = "GTA Stories Collection"; buildConfigField("boolean", "IS_DUO", "true"); buildConfigField("boolean", "IS_COD", "false"); buildConfigField("boolean", "IS_GHOST", "false") }
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { buildConfig = true; aidl = true }
    sourceSets {
        getByName("main") {
            java.srcDir("../third_party/ppsspp/android/src")
            aidl.srcDir("../third_party/ppsspp/android/src")
            res.srcDir("../third_party/ppsspp/android/res")
            res.srcDir("../third_party/ppsspp/android/normal/res")
            res.srcDir("../third_party/ppsspp/android/src/main/res")
            assets.srcDir("../third_party/ppsspp/assets")
        }
    }
}
dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("com.google.protobuf:protobuf-javalite:4.36.2")
}
protobuf {
    protoc { artifact = "com.google.protobuf:protoc:4.36.2" }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins { register("java") { option("lite") } }
        }
    }
}
