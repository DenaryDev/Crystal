pluginManagement {
    includeBuild("build-logic")

    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("net.fabricmc.fabric-loom") version "1.20-SNAPSHOT" apply false
}

apply<net.fabricmc.loom.LoomRepositoryPlugin>()

rootProject.name = "crystal"

val includeCore = providers.gradleProperty("includeCore").map { it.toBoolean() }.orElse(false).get()

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/") { name = "papermc" }
        maven("https://repo.rafaelkauwu.me/public/") { name = "rafaelkauwu-public" }

        if (includeCore) {
            maven("https://repo.rafaelkauwu.me/private/") {
                name = "rafaelkauwu"
                credentials(PasswordCredentials::class)
            }
        }
    }
}

submodule("common")
submodule("paper")
submodule("fabric")
submodule("velocity")

if (includeCore) {
    submodule("core")
}

submodule("universal")

fun submodule(name: String) {
    include(name)
    project(":$name").apply {
        this.projectDir = file("modules/$name")
        this.name = "crystal-$name"
    }
}
