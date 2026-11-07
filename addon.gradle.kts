tasks.withType<JavaExec>().configureEach {
    if (name.startsWith("runServer")) {
        // -PgameTests[=pattern] runs the game tests headless in a fresh world and exits with their result.
        val gameTests = providers.gradleProperty("gameTests").orNull
        val gameTestDir = layout.projectDirectory.dir("run/gametest").asFile
        if (gameTests != null) {
            systemProperty("uraltezauber.gametest", gameTests.ifEmpty { "all" })
        }
        doFirst("stripClientOnlyRuntimeMods") {
            // Declared inside the action so the configuration cache can serialize it
            val optionalMods = listOf(
                "serverutilities", "twilightforest", "et-futurum", "backhand", "waila", "notenoughitems",
                "codechickencore", "hodgepodge", "bugtorch", "catalogue", "wawelauth", "vintageresourcify", "vrap",
                "vintagedamageindicators", "euphoria"
            )
            classpath = classpath.filter { file ->
                !file.name.contains("angelica", ignoreCase = true) &&
                    (gameTests == null || optionalMods.none { file.name.contains(it, ignoreCase = true) })
            }
        }
        doFirst("prepareGameTestServer") {
            if (gameTests != null) {
                gameTestDir.mkdirs()
                java.io.File(gameTestDir, "world").deleteRecursively()
                java.io.File(gameTestDir, "eula.txt").writeText("eula=true\n")
                java.io.File(gameTestDir, "server.properties").writeText(
                    listOf(
                        "online-mode=false",
                        "server-ip=127.0.0.1",
                        "server-port=25567",
                        "level-type=FLAT",
                        "generate-structures=false",
                        "spawn-animals=false",
                        "spawn-monsters=false",
                        "spawn-npcs=false",
                    ).joinToString("\n", postfix = "\n")
                )
                workingDir = gameTestDir
            }
        }
    }
}
