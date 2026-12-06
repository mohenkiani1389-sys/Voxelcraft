plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.voxelcraft.game"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.voxelcraft.game"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

// ۱. تعریف یک کانفیگ برای فایل‌های native
configurations {
    create("natives")
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.badlogicgames.gdx:gdx:1.11.0")
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.11.0")
    // ۲. وابستگی native رو به کانفیگ جدید اضافه می‌کنیم
    add("natives", "com.badlogicgames.gdx:gdx-platform:1.11.0:natives-arm64-v8a")
}

// ۳. تسکی که فایل‌های .so رو دانلود و در libs/arm64-v8a کپی می‌کنه
tasks.register<Copy>("copyAndroidNatives") {
    val outputDir = file("libs/arm64-v8a")
    doFirst {
        outputDir.mkdirs()
    }
    from(configurations.getByName("natives").map { zipTree(it) })
    into(outputDir)
    include("*.so")
}

// ۴. قبل از بیلد، تسک کپی اجرا بشه
tasks.named("preBuild").configure {
    dependsOn("copyAndroidNatives")
}
