plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.mykeyboard"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.keyboardm92"
        minSdk = 24
        targetSdk = 34
        versionCode = 29
        versionName = "3.5"
        buildConfigField("String", "GIPHY_KEY", "\"" + (System.getenv("GIPHY_KEY") ?: "") + "\"")

        // مترجم ML Kit يحمل libtranslate_jni.so لأربع معماريات = ٦٠ ميغا من أصل ٦٨.
        // الجوال و Google TV كلاهما ARM، فنسختا x86 و x86_64 (٣٣ ميغا) تُنزَّل ولا تُستخدم أبدًا
        // فتُبطئ التنزيل والتثبيت. نُبقي ARM فقط: ٦٤-بت للأجهزة الحديثة و٣٢-بت للقديمة.
        // (يعني أن النسخة لم تعد تعمل على محاكي x86 — لا حاسب هنا أصلًا)
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    // نسختان: الجوال، وتلفزيون Google TV (تطبيق مستقل)
    flavorDimensions += "device"
    productFlavors {
        create("phone") {
            // رقم الإصدار يزيد وحده مع كل بناء على GitHub ليعرف زر «تحديث التطبيق» أن هناك نسخة أحدث
            val ciRunP = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
            if (ciRunP != null) versionCode = 100 + ciRunP
            dimension = "device"
            buildConfigField("boolean", "IS_TV", "false")
            manifestPlaceholders["appLabel"] = "AxoraKeyM92"
        }
        create("tv") {
            dimension = "device"
            // معرّف مستقل للتلفاز (بدل لاحقة .tv) حتى يميّزه النظام عن الجوال دون تعارض
            applicationId = "com.example.keyboardtvm92"
            versionNameSuffix = "-tv"
            buildConfigField("boolean", "IS_TV", "true")
            manifestPlaceholders["appLabel"] = "AxoraKeyTVM92"
            // التلفاز فقط: رقم الإصدار يزيد وحده مع كل بناء على GitHub، فيعرف زر «تحديث التطبيق» أن هناك نسخة أحدث
            val ciRun = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
            if (ciRun != null) versionCode = 100 + ciRun
        }
    }

    // مفتاح توقيع ثابت (من أسرار GitHub) حتى تُثبَّت التحديثات فوق النسخة السابقة
    val m92Key = file("m92.jks")
    signingConfigs {
        create("m92") {
            if (m92Key.exists()) {
                storeFile = m92Key
                storePassword = System.getenv("M92_KEY_PASS")
                keyAlias = "m92"
                keyPassword = System.getenv("M92_KEY_PASS")
            }
        }
    }
    buildTypes {
        getByName("debug") {
            if (m92Key.exists()) signingConfig = signingConfigs.getByName("m92")
        }
    }

    buildFeatures {
        buildConfig = true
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
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.mlkit:translate:17.0.3")
}
