import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesFile = rootProject.file(
    providers.environmentVariable("CAULIFT_SIGNING_FILE").getOrElse("keystore.properties")
)
val keystoreProperties = Properties()
val signingPropertiesLoaded = if (keystorePropertiesFile.isFile) {
    runCatching {
        keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
    }.isSuccess
} else false
val signingPropertyNames = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
val missingSigningProperties = signingPropertyNames.filter {
    keystoreProperties.getProperty(it).isNullOrBlank()
}
val releaseKeystoreFile = keystoreProperties.getProperty("storeFile")
    ?.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
val releaseSigningError = when {
    !signingPropertiesLoaded ->
        "release 서명 설정이 없습니다. 루트 keystore.properties를 로컬에서 작성해 주세요."
    missingSigningProperties.isNotEmpty() ->
        "keystore.properties에 필수 항목이 없습니다: ${missingSigningProperties.joinToString()}."
    releaseKeystoreFile?.isFile != true ->
        "release 서명키 파일을 찾을 수 없습니다. keystore.properties의 storeFile을 확인해 주세요."
    else -> null
}

val validateReleaseSigningConfiguration = tasks.register("validateReleaseSigningConfiguration") {
    group = "verification"
    description = "로컬 release 서명 설정의 필수 항목과 키 파일 존재 여부를 확인합니다."
    // 비밀값은 검증 태스크의 입력이나 오류 메시지에 포함하지 않는다.
    inputs.property("configurationError", releaseSigningError.orEmpty())
    doLast {
        val error = inputs.properties["configurationError"] as String
        if (error.isNotEmpty()) throw GradleException(error)
    }
}

tasks.configureEach {
    if (name in setOf("preReleaseBuild", "validateSigningRelease", "preServerDemoBuild", "validateSigningServerDemo")) {
        dependsOn(validateReleaseSigningConfiguration)
    }
}

android {
    namespace = "com.cau.lift"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.cau.lift"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseSigningError == null) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                storeType = "JKS"
            }
        }
    }

    buildTypes {
        release {
            // 서명 정보가 없으면 검증 태스크에서 중단한다. debug 키로 대체하지 않는다.
            signingConfig = signingConfigs.findByName("release")
            // 시작 충돌의 원인 분리를 위해 release 난독화·축소·최적화를 임시 비활성화한다.
            isMinifyEnabled = false
            isShrinkResources = false
            optimization {
                enable = false
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
        create("serverDemo") {
            initWith(getByName("release"))
            applicationIdSuffix = ".demo"
            matchingFallbacks += "release"
        }
    }
    // 모의 서버에 연결하는 두 빌드만 로컬 네트워크와 HTTP를 사용한다.
    sourceSets.getByName("serverDemo").manifest.srcFile("src/debug/AndroidManifest.xml")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
