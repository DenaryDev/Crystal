plugins {
    id("crystal.common")
    id("net.fabricmc.fabric-loom")
}

base {
    archivesName = libs.versions.minecraft.map { minecraft -> "Crystal-Fabric-mc$minecraft" }
}

publishing.publications.named<MavenPublication>("maven") {
    val projectVersion = providers.gradleProperty("projectVersion").get()
    val minecraftVersion = libs.versions.minecraft.get()
    val snapshotSuffix = "-SNAPSHOT"
    val baseVersion = projectVersion.removeSuffix(snapshotSuffix)
    val suffix = if (projectVersion.endsWith(snapshotSuffix)) snapshotSuffix else ""
    version = "$baseVersion+$minecraftVersion$suffix"
}

val bundledRuntime = configurations.create("bundledRuntime") {
    isCanBeConsumed = false
    isCanBeDeclared = false
    extendsFrom(configurations.api.get(), configurations.implementation.get())
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
}

dependencies {
    api(project(":crystal-common"))

    minecraft(libs.minecraft)
    compileOnly(libs.fabric.loader)
    compileOnly(libs.fabric.api)
    "localRuntime"(libs.fabric.loader)
    "localRuntime"(libs.fabric.api)
    "localRuntime"(libs.adventure.platform.fabric)

    compileOnlyApi(libs.adventure.minimessage)
    compileOnly(libs.adventure.platform.mod.shared) {
        isTransitive = false
    }

    testImplementation(libs.fabric.api)
    testRuntimeOnly(libs.adventure.minimessage)
    testRuntimeOnly(libs.adventure.platform.mod.shared) {
        isTransitive = false
    }
}

extraJavaModuleInfo {
    // Loom assigns a content-dependent name to the processed Minecraft server JAR.
    afterEvaluate {
        automaticModule(loom.namedMinecraftJars.singleFile.name, "minecraft.server.deobf")
    }
    automaticModule("com.mojang:authlib", "authlib")
    automaticModule("com.mojang:datafixerupper", "datafixerupper")
    automaticModule("net.fabricmc.fabric-api:fabric-api-base", "fabric.api.base")
    automaticModule("net.fabricmc.fabric-api:fabric-lifecycle-events-v1", "fabric.lifecycle.events.v1")
    automaticModule("net.fabricmc.fabric-api:fabric-message-api-v1", "fabric.message.api.v1")
    automaticModule("net.fabricmc.fabric-api:fabric-networking-api-v1", "fabric.networking.api.v1")
    module("net.fabricmc:fabric-loader", "net.fabricmc.loader") {
        exports("net.fabricmc.api")
        exports("net.fabricmc.loader.api")
        ignoreServiceProvider(
            $$"net.fabricmc.tinyremapper.TinyRemapper$CLIExtensionProvider",
            $$"net.fabricmc.tinyremapper.extension.mixin.MixinExtension$CLIProvider"
        )
    }
}

loom {
    serverOnlyMinecraftJar()

    runs {
        remove(getByName("client"))
        named("server") {
            runDirectory.set(layout.settingsDirectory.dir("run/fabric"))
        }
    }
}

tasks {
    test {
        workingDir(layout.buildDirectory)
    }

    processResources {
        val metadata = mapOf(
            "version" to project.version.toString(),
            "minecraft" to libs.versions.minecraft.get(),
            "loader" to libs.versions.fabric.loader.get(),
            "api" to libs.versions.fabric.api.get(),
            "adventure" to libs.versions.adventure.platform.mod.get()
        )

        inputs.properties(metadata)
        filesMatching("fabric.mod.json") {
            expand(metadata)
        }
    }

    shadowJar {
        configurations.set(listOf(bundledRuntime))
    }
}
