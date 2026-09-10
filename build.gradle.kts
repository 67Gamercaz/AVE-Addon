plugins {
    alias(libs.plugins.fabric.loom)
    kotlin("jvm")
}

base {
    archivesName = properties["archives_base_name"] as String
    version = libs.versions.mod.version.get()
    group = properties["maven_group"] as String
}

repositories {
    maven {
        name = "meteor-maven"
        url = uri("https://maven.meteordev.org/releases")
    }
    maven {
        name = "meteor-maven-snapshots"
        url = uri("https://maven.meteordev.org/snapshots")
    }
    mavenCentral()

    maven { url = uri("https://maven.fabricmc.net/") }

    maven("https://repo.spongepowered.org/repository/maven-public/")
}

loom {
    mixin {
        defaultRefmapName.set("ave-addon-refmap.json")
    }
}

dependencies {
    // Fabric
    minecraft(libs.minecraft)
    mappings("net.fabricmc:yarn:1.21.11+build.1:v2")
    modImplementation(libs.fabric.loader)

    // Meteor
    modImplementation(libs.meteor.client)
    implementation(kotlin("stdlib-jdk8"))

    // Java Audio Video Encoder (JAVE2) - Core & Linux Native Binary
    implementation("ws.schild:jave-core:3.5.0")
    include("ws.schild:jave-core:3.5.0")

    implementation("ws.schild:jave-nativebin-linux64:3.5.0")
    include("ws.schild:jave-nativebin-linux64:3.5.0")
}

tasks {
    val prismModsDir = file(
        "/home/arvie/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher/instances/1.21.11/minecraft/mods"
    )

    val copyToPrismLauncher by registering {
        dependsOn(jar)

        doLast {
            val source = jar.get().archiveFile.get().asFile
            val destination = prismModsDir.resolve(source.name)

            if (destination.exists()) {
                destination.delete()
                logger.lifecycle("Anjay, JAR lama dihapus: ${destination.name}")
            }

            source.copyTo(destination)

            logger.lifecycle("Anjay, JAR baru dikirim ke PrismLauncher: ${destination.absolutePath}")
        }
    }

    build {
        finalizedBy(copyToPrismLauncher)
    }

    processResources {
        val propertyMap = mapOf(
            "version" to project.version,
            "mc_version" to libs.versions.minecraft.get()
        )

        inputs.properties(propertyMap)

        filteringCharset = "UTF-8"

        filesMatching("fabric.mod.json") {
            expand(propertyMap)
        }
    }

    jar {
        inputs.property("archivesName", project.base.archivesName.get())

        from("LICENSE") {
            rename { "${it}_${inputs.properties["archivesName"]}" }
        }
    }

    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release = 21
        options.compilerArgs.add("-Xlint:deprecation")
        options.compilerArgs.add("-Xlint:unchecked")
    }
}

kotlin {
    jvmToolchain(21)
}
