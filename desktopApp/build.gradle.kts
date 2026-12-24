import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
}

compose.desktop {
    application {
        mainClass = "com.spike.beatgrid.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "BeatGridCmpSpike"
            packageVersion = "0.1.0"
        }
    }
}

tasks.register<JavaExec>("runHeadlessCheck") {
    group = "verification"
    mainClass.set("com.spike.beatgrid.desktop.HeadlessCheck")
    classpath = sourceSets["main"].runtimeClasspath
}
