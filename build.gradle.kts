import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Usage

buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    id("com.android.application") version "9.5.3" apply false
    id("com.android.library") version "9.5.3" apply false
    id("com.android.dynamic-feature") version "9.5.3" apply false
    id("com.google.devtools.ksp") version "2.3.16" apply false
}

allprojects {
    repositories {
        google()
        mavenCentral()
        whenObjectAdded {
            throw GradleException("Declare dependency repositories in the root build script.")
        }
    }
}

val ktlint = configurations.create("ktlint") {
    isTransitive = false
    attributes {
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.SHADOWED))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
    }
}

dependencies {
    add(ktlint.name, "com.pinterest.ktlint:ktlint-cli:1.7.1")
}

listOf("styleCheck", "styleFormat").forEach { taskName ->
    tasks.register<JavaExec>(taskName) {
        group = "verification"
        description = if (taskName == "styleFormat") "Format Kotlin sources" else "Check Kotlin formatting"
        mainClass.set("com.pinterest.ktlint.Main")
        classpath = ktlint
        jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
        if (taskName == "styleFormat") args("-F")
        args("--editorconfig=ci/ktlint.defaults")
        args("app/src/**/*.kt", "core/src/**/*.kt", "favorite/src/**/*.kt")
    }
}
