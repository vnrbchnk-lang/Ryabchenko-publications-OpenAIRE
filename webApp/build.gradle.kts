import java.security.MessageDigest
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val wasmDistribution = layout.buildDirectory.dir("dist/wasmJs/productionExecutable")
val offlineDistribution = layout.buildDirectory.dir("dist/offline")

tasks.register<Sync>("offlineBrowserDistribution") {
    val outputDirectory = offlineDistribution
    dependsOn("wasmJsBrowserDistribution")
    from(wasmDistribution)
    into(outputDirectory)
    exclude("**/*.map")
    doLast {
        val directory = outputDirectory.get().asFile
        val index = directory.resolve("index.html")
        val html = index.readText().replace("</head>", "    <meta name=\"openaire-offline\">\n</head>")
        index.writeText(html)

        val assets = directory.walkTopDown().filter { it.isFile && it.name != "offline-manifest.js" }
            .sortedBy { it.relativeTo(directory).invariantSeparatorsPath }.toList()
        val digest = MessageDigest.getInstance("SHA-256")
        val paths = assets.map {
            val path = it.relativeTo(directory).invariantSeparatorsPath
            digest.update(path.toByteArray())
            digest.update(it.readBytes())
            path
        }
        val version = digest.digest().take(8).joinToString("") { "%02x".format(it) }
        directory.resolve("offline-manifest.js").writeText(
            "self.openaireVersion = '$version';\n" +
                "self.openaireAssets = [${paths.joinToString { "'$it'" }}];\n",
        )
    }
}

kotlin {
    js {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))

            implementation(libs.compose.ui)
        }
    }
}
