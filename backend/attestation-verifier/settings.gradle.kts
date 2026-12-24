pluginManagement {
    repositories { gradlePluginPortal(); google(); mavenCentral() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri(providers.gradleProperty("keyAttestationRepository").orElse("/tmp/keyattestation-repo").get()) }
    }
}
rootProject.name = "foliovault-attestation-verifier"
