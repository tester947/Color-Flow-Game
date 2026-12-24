import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    testImplementation(libs.junit)
}

tasks.test {
    inputs.dir(rootProject.file("app/src/main/assets"))
    systemProperty("levels.dir", rootProject.file("app/src/main/assets").path)
    maxHeapSize = "2g"
}

/** Rebuilds the bundled level packs. The output is deterministic for a given seed. */
tasks.register<JavaExec>("generateLevels") {
    group = "color flow"
    description = "Regenerates app/src/main/assets/levels.txt and daily.txt"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("io.github.tester947.colorflow.gen.GenerateLevelsKt")
    args(rootProject.file("app/src/main/assets").path)
    maxHeapSize = "3g"
}
