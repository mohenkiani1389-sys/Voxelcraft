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
        
        // حذف محدودیت معماری برای اینکه کتابخانه‌ها راحت‌تر پیدا بشن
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

    // ۱. این بخش به Gradle می‌گه فایل‌های .so رو از پوشه libs هم بخون
    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("libs")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            // ۲. این خط از حذف شدن فایل .so جلوگیری می‌کنه
            useLegacyPackaging = true
        }
    }
}

// ۳. یک کانفیگ جدید برای فایل‌های native می‌سازیم
val natives by configurations.creating

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.badlogicgames.gdx:gdx:1.11.0")
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.11.0")
    
    // ۴. وابستگی native رو به کانفیگ جدید وصل می‌کنیم
    natives("com.badlogicgames.gdx:gdx-platform:1.11.0:natives-arm64-v8a")
}

// ۵. تسکی که فایل‌های .so رو دانلود و در پوشه libs/arm64-v8a کپی می‌کنه
tasks.register<Copy>("copyAndroidNatives") {
    val outputDir = file("libs/arm64-v8a")
    doFirst {
        outputDir.mkdirs()
    }
    from(natives.map { zipTree(it) })
    into(outputDir)
    include("*.so")
}

// ۶. قبل از شروع بیلد، تسک کپی اجرا بشه
tasks.named("preBuild").configure {
    dependsOn("copyAndroidNatives")
}
