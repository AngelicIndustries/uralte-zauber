tasks.withType<JavaExec>().configureEach {
    if (name.startsWith("runServer")) {
        doFirst("stripClientOnlyRuntimeMods") {
            classpath = classpath.filter { file ->
                listOf("ModularUI2", "angelica")
                    .none { modName -> file.name.contains(modName, ignoreCase = true) }
            }
        }
    }
}
