plugins {
    id("org.jetbrains.kotlin.jvm") version "2.2.0"
    application
}
dependencies {
    implementation("com.android.keyattestation:keyattestation:0.4-fv.be5bf303")
    implementation("com.google.code.gson:gson:2.11.0")
    testImplementation("junit:junit:4.13.2")
}
kotlin { jvmToolchain(21) }
application {
    mainClass.set("com.foliovault.attestation.MainKt")
    applicationDefaultJvmArgs = listOf("-Dfile.encoding=UTF-8")
}

tasks.test {
    systemProperty(
        "foliovault.attestation.testdata",
        rootProject.projectDir.resolve("../android-keyattestation/testdata").absolutePath,
    )
}
