plugins {
//    id("dev.isxander.modstitch.base") version "0.5.12"
    id("dev.isxander.modstitch.base") version "0.8.4"
    id("dev.isxander.modstitch.publishing") version "0.8.4"
    id("com.gradleup.shadow") version "9.4.1"
}

fun prop(name: String, consumer: (prop: String) -> Unit) {
    (findProperty(name) as? String?)
        ?.let(consumer)
}

val minecraft = property("deps.minecraft") as String
val modVersionStr = property("mod_version").toString()
val releaseChannel = project.findProperty("release_channel") as? String ?: "release"
val withCreate = providers.gradleProperty("with_create")
    .map { it.isEmpty() || it.equals("true", ignoreCase = true) }
    .orElse(false)
    .get()

// Fabric supplies separate resource and data pack metadata for these targets.
if (project.name in setOf("1.21.11-fabric", "26.4-fabric")) {
    tasks.named<ProcessResources>("processResources") { exclude("pack.mcmeta") }
}

sourceSets {
    main {
        resources {
            val recipesVersion = if (minecraft == "26.4") "26.3" else minecraft
            srcDir(rootProject.file("src/resources_per_version/$recipesVersion/resources"))
        }
    }
}

if (modstitch.isModDevGradleLegacy) {
    // Forge uses SRG members at runtime. Modstitch generates this refmap with the mixin AP.
    tasks.named<ProcessResources>("processResources") {
        inputs.property("legacyMixinRefmap", "wands.refmap.json")
        filesMatching("wands.mixins.json") {
            filter { line: String -> if (line.trim() == "{") "{\n  \"refmap\": \"wands.refmap.json\"," else line }
        }
    }
}
// All dependencies should be specified through modstitch's proxy configuration.
// Wondering where the "repositories" block is? Go to "stonecutter.gradle.kts"
// If you want to create proxy configurations for more source sets, such as client source sets,
// use the modstitch.createProxyConfigurations(sourceSets["client"]) function.
repositories {
    if (minecraft == "26.4") {
        maven("https://libraries.minecraft.net/") {
            content { includeVersionByRegex("org\\.lwjgl", "lwjgl.*", ".*-mojang") }
            metadataSources {
                mavenPom()
                artifact()
            }
        }
    }
    maven("https://api.modrinth.com/maven") {
        content {
            includeModule("maven.modrinth", "ae2")
            includeModule("maven.modrinth", "refined-storage")
            includeModule("maven.modrinth", "yawp")
            includeModule("maven.modrinth", "factions")
            includeModule("maven.modrinth", "odyssey-claims")
            includeModule("maven.modrinth", "Ce6I4WUE") // Mekanism
        }
    }
    if (withCreate) {
        maven("https://maven.createmod.net/")
        maven("https://mvn.devos.one/releases/")
        maven("https://mvn.devos.one/snapshots/")
        maven("https://maven.ithundxr.dev/snapshots/")
        maven("https://maven.tterrag.com/")
        maven("https://raw.githubusercontent.com/Fuzss/modresources/main/maven/")
        maven("https://jitpack.io/")
    }
    maven("https://maven.teamresourceful.com/repository/maven-public/") {
        content { includeGroup("earth.terrarium.cadmus") }
    }
    maven("https://maven.shedaniel.me/")
    maven("https://maven.terraformersmc.com/releases/")
    maven("https://maven.jamieswhiteshirt.com/libs-release/") {
        content {
            includeGroup("com.jamieswhiteshirt")
        }
    }
    if (modstitch.isLoom && minecraft == "26.2") {
        // Minecraft 26.2 uses 4-part coordinates (org.lwjgl:lwjgl:3.4.1:unsafe), which makes
        // Fabric Loom 1.14.9's LibraryContext.supportsJava19OrLater() return false and trigger
        // forceLWJGLFromMavenCentral(). That adds an exclusiveContent rule restricting org.lwjgl
        // to Maven Central, breaking Mojang's patched lwjgl-freetype hosted on libraries.minecraft.net.
        // Pre-registering MavenCentralLWJGL without exclusiveContent bypasses that filter.
        maven("https://repo.maven.apache.org/maven2/") {
            name = "MavenCentralLWJGL"
            content { includeGroup("org.lwjgl") }
        }
    }
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jspecify" && requested.name == "jspecify") {
            useVersion("1.0.0")
            because("satisfy strict constraint of minecraft-dependencies")
        }
    }
}

val shade: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

configurations.named("implementation") {
    extendsFrom(shade)
}
configurations.findByName("additionalRuntimeClasspath")?.extendsFrom(shade)

dependencies {
    shade("org.commonmark:commonmark:0.24.0")
    shade("org.commonmark:commonmark-ext-gfm-tables:0.24.0")
    shade("com.twelvemonkeys.imageio:imageio-webp:3.12.0")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testImplementation("com.google.code.gson:gson:2.11.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    modstitch.loom {
        modstitchModImplementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric-api")}")
        modstitchModImplementation("com.terraformersmc:modmenu:${property("modmenu_version")}")

    }
    val loaderSuffix = when {
        modstitch.isLoom -> "fabric"
        modstitch.isModDevGradleRegular -> "neoforge"
        else -> "forge"
    }

    prop("cloth_config_version") { version ->
        modstitchModApi("me.shedaniel.cloth:cloth-config-$loaderSuffix:$version") {
            if (modstitch.isLoom) exclude(group = "net.fabricmc.fabric-api")
        }
    }
    val rtreeVersion=property("rtree_version")
    val opac=property("opac")
    val goml=property("goml")
    val flan=property("flan")
    val ftbChunks=property("ftb_chunks")
    val ftbLibrary=property("ftb_library")
    for (provider in listOf("yawp", "cadmus", "factions", "ae2", "refined_storage",
            "sophisticated_backpacks", "sophisticated_core", "curios")) {
        prop(provider) { dependency ->
            modstitchModCompileOnly(dependency) { isTransitive = false }
        }
    }
    prop("mekanism") { dependency ->
        modstitchModCompileOnly(dependency) { isTransitive = false }
    }
    if(rtreeVersion!=""){
        modstitchModCompileOnly("com.jamieswhiteshirt:rtree-3i-lite-fabric:${rtreeVersion}")
    }
    if(opac!=""){
        modstitchModCompileOnly("$opac")
    }
    if(goml!=""){
        modstitchModCompileOnly("$goml")
    }
    if(flan!=""){
        modstitchModCompileOnly("$flan")
    }
    if(ftbChunks!=""){
        modstitchModCompileOnly("$ftbChunks")
    }
    if(ftbLibrary!=""){
        modstitchModCompileOnly("$ftbLibrary")
    }
    if (withCreate) {
        prop("create_dev") { dependency ->
            modstitchModRuntimeOnly(dependency) {
                if (modstitch.isLoom) {
                    exclude(group = "net.fabricmc.fabric-api")
                    exclude(group = "dev.engine-room.flywheel", module = "flywheel-fabric-api-$minecraft")
                    exclude(group = "io.github.llamalad7", module = "mixinextras-fabric")
                }
            }
        }
        prop("create_dev_slim") { dependency ->
            modstitchModRuntimeOnly(dependency) {
                isTransitive = false
            }
        }
        prop("create_dev_deps") { deps ->
            deps.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { dependency ->
                modstitchModRuntimeOnly(dependency)
            }
        }
    }
}

modstitch {
    minecraftVersion = minecraft

    // Alternatively use stonecutter.eval if you have a lot of versions to target.
    // https://stonecutter.kikugie.dev/stonecutter/guide/setup#checking-versions
    //javaTarget = when (minecraft) {
    //    "1.20.1" -> 17
    //    "1.21.1" -> 21
    //    "1.21.9" -> 21
    //    else -> throw IllegalArgumentException("Please store the java version for ${property("deps.minecraft")} in build.gradle.kts!")
    //}

    // If parchment doesnt exist for a version yet you can safely
    // omit the "deps.parchment" property from your versioned gradle.properties
    parchment {
        prop("deps.parchment") { mappingsVersion = it }
    }

    // This metadata is used to fill out the information inside
    // the metadata files found in the templates folder.
    metadata {
        modId = "wands"
        modName = "BuildingWands"
        modVersion = modVersionStr
        modGroup = "net.nicguzzo"
        modAuthor = "Nicguzzo"

        fun <K: Any, V: Any> MapProperty<K, V>.populate(block: MapProperty<K, V>.() -> Unit) {
            block()
        }

        replacementProperties.populate {
            // You can put any other replacement properties/metadata here that
            // modstitch doesn't initially support. Some examples below.
            put("mod_issue_tracker", "https://github.com/nicguzzo/wands/issues")
            val clothVersion = findProperty("cloth_config_version") as? String
            put("cloth_config_version", clothVersion.orEmpty())
            put("fabric_dependencies", if (minecraft == "26.4") {
                """{"minecraft":"~26.4","fabric-api":"*","fabricloader":">=0.20.1","cloth-config":">=$clothVersion"}"""
            } else {
                """{"cloth-config":">=$clothVersion"}"""
            })
            val isNeoForge26_4 = project.name == "26.4-neoforge"
            put("neoforge_version_constraint", if (isNeoForge26_4) {
                "versionRange = \"[${property("deps.neoforge")},)\""
            } else "")
            put("neoforge_minecraft_constraint", if (isNeoForge26_4) {
                "versionRange = \"[26.4,26.5)\""
            } else "")
            val claimApiVersions = listOf("yawp", "cadmus", "factions").mapNotNull { id ->
                (findProperty("${id}_min") as? String)?.let { id to it }
            }
            put("claim_version_breaks", claimApiVersions.joinToString(prefix = "{", postfix = "}") { (id, min) ->
                "\"$id\": \"<$min\""
            })
            put("claim_dependencies", claimApiVersions.joinToString("\n") { (id, min) ->
                """
                [[dependencies.wands]]
                    modId = "$id"
                    ${if (modstitch.isModDevGradleLegacy) "mandatory = false" else "type = \"optional\""}
                    versionRange = "[$min,)"
                    ordering = "NONE"
                    side = "BOTH"
                """.trimIndent()
            })

            put("minecraft_version_range", when (property("deps.minecraft")) {
                "1.20.1" -> "[1.20.1,)"
                "1.21.1" -> "[1.21.1,)"
                "1.21.11" -> "[1.21.11,)"
                "26.1.2" -> "[26.1.2,)"
                "26.2" -> "[26.2,)"
                "26.3" -> "[26.3,)"
                "26.4" -> "[26.4,)"
                else -> throw IllegalArgumentException("Please set mc range version for ${property("deps.minecraft")} in build.gradle.kts")
            })
            put("forge_version_range", when (property("deps.minecraft")) {
                "1.20.1" -> "[47,)"
                "1.21.1" -> ""
                "1.21.11" -> ""
                "26.1.2" -> ""
                "26.2" -> ""
                "26.3", "26.4" -> ""
                else -> throw IllegalArgumentException("Please set forge version for ${property("deps.minecraft")} in build.gradle.kts")
            })

            put("pack_format", when (property("deps.minecraft")) {
                "1.20.1" -> 15
                "1.21.1" -> 34
                "1.21.11" -> 75
                "26.1.2" -> 84
                "26.2" -> 88
                "26.3" -> 97
                "26.4" -> 104
                else -> throw IllegalArgumentException("Please store the resource pack version for ${property("deps.minecraft")} in build.gradle.kts! https://minecraft.wiki/w/Pack_format")
            }.toString())
        }
    }

    // Fabric Loom (Fabric)
    loom {
        // It's not recommended to store the Fabric Loader version in properties.
        // Make sure its up to date.
        fabricLoaderVersion = if (minecraft == "26.4") "0.20.1" else "0.19.2"

        // Configure loom like normal in this block.
        configureLoom {
            if (project.name == "1.21.1-fabric") {
                val directory = rootProject.file("tests/gametest")
                val testMod = sourceSets.create("gameTest") {
                    java.srcDir(directory.resolve("java"))
                    resources.srcDir(directory.resolve("resources"))
                    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
                    runtimeClasspath += sourceSets.main.get().runtimeClasspath
                }
                mods.create("wands-tests") { sourceSet(testMod) }
                runs.register("gameTest") {
                    server()
                    property("fabric-api.gametest")
                    property("fabric-api.gametest.report-file", project.layout.buildDirectory.file("gametest/results.xml").get().asFile.absolutePath)
                    source(testMod)
                    runDir("build/gametest")
                }
            }
            runs {
                named("client") {
                    programArgs("--width", "1920", "--height", "1080")
                    if (stonecutter.eval(stonecutter.current.version, ">=26.3")) {
                        programArgs("--graphicsBackend", "vulkan")
                    }
                }
            }
        }
    }

    // ModDevGradle (NeoForge, Forge, Forgelike)
    moddevgradle {
        // NFRT 2.0.31 scales Vineflower's -Xmx with CPU core count (avoiding 4G OOMs on high-core CPUs)
        // and fixes the anonymous HolderSet.contents() override on MC 26.3.
        project.extensions.configure<net.neoforged.nfrtgradle.NeoFormRuntimeExtension> {
            version.set("2.0.31")
        }

        if (sc.current.project.endsWith("neoforge")) {

            if (sc.current.parsed eq "1.21.1") { neoFormVersion = "1.21.1-20240808.144430" }
            else if (sc.current.parsed eq "26.1.2") { neoFormVersion = "26.1.2-1" }
            else if (sc.current.parsed eq "26.3") { neoFormVersion = "26.3-1" }

            neoForgeVersion = "${property("deps.neoforge")}"
        } else
        {
            forgeVersion = "${property("deps.forge")}"
        }
        //enable {
        //    prop("deps.forge") { forgeVersion = it }
        //    prop("deps.neoform") { neoFormVersion = it }
        //    prop("deps.neoforge") { neoForgeVersion = it }
        //    prop("deps.mcp") { mcpVersion = it }
        //}

        // Configures client and server runs for MDG, it is not done by default
        defaultRuns()

        // This block configures the `neoforge` extension that MDG exposes by default,
        // you can configure MDG like normal from here
        //configureNeoforge {
        //    runs.all {
        //        programArgs("--width", "1024", "--height", "768")
        //    }
        //}
    }

    mixin {
        // You do not need to specify mixins in any mods.json/toml file if this is set to
        // true, it will automatically be generated.
        addMixinsToModManifest = true

        configs.register("wands")
        if (project.hasProperty("factions")) configs.register("wands-factions")

        // Most of the time you wont ever need loader specific mixins.
        // If you do, simply make the mixin file and add it like so for the respective loader:
        if (isLoom) configs.register("wands-fabric")
        if (isModDevGradleRegular) configs.register("wands-neoforge")
        if (isModDevGradleLegacy) configs.register("wands-forge")
    }
}

// Stonecutter constants for mod loaders.
// See https://stonecutter.kikugie.dev/stonecutter/guide/comments#condition-constants
var constraint: String = name.split("-")[1]

stonecutter {
    //consts(
    //    "fabric" to constraint.equals("fabric"),
    //    "neoforge" to constraint.equals("neoforge"),
    //    "forge" to constraint.equals("forge"),
    //    "vanilla" to constraint.equals("vanilla")
    //)
    constants {
        put("fabric"  , modstitch.isLoom)
        put("neoforge", modstitch.isModDevGradleRegular)
        put("forge"   , modstitch.isModDevGradleLegacy)
        put("has_opac",       !("${property("opac")}".isNullOrEmpty()) )
        put("has_ftb_chunks", !("${property("ftb_chunks")}".isNullOrEmpty()) )
        put("has_flan",       !("${property("flan")}".isNullOrEmpty()) )
        put("has_goml",       !("${property("goml")}".isNullOrEmpty()) )
        put("has_ae2", project.hasProperty("ae2"))
        put("has_refined_storage", project.hasProperty("refined_storage"))
        put("has_sophisticated_backpacks", project.hasProperty("sophisticated_backpacks"))
        put("has_yawp", project.hasProperty("yawp"))
        put("has_cadmus", project.hasProperty("cadmus"))
        put("has_mekanism", project.hasProperty("mekanism"))
        put("has_factions", project.hasProperty("factions"))
        //put("has_opac",       false)
        //put("has_ftb_chunks", false)
        //put("has_flan",       false)
        //put("has_goml",       false)
    }
    replacements {
        string {
            direction = eval(current.version, ">=26.1")

            replace(".GuiGraphics", ".GuiGraphicsExtractor")
            replace("GuiGraphics gui", "GuiGraphicsExtractor gui")
            replace("GuiGraphics.class", "GuiGraphicsExtractor.class")
            replace("ClickType", "ContainerInput")
            replace("TooltipComponentCallback", "ClientTooltipComponentCallback")
            replace("gui.drawString(", "gui.text(")
            replace("gui.renderItem(", "gui.item(")
            replace("ExtendedScreenHandlerType<","ExtendedMenuType<")
            replace("playS2C()","clientboundPlay()")
            replace("playC2S()","serverboundPlay()")
            replace("ExtendedScreenHandlerFactory<","ExtendedMenuProvider<")

        }

        //string {
        //    direction = eval(current.version, ">=1.21.11")
        //   replace("new ResourceLocation", "Identifier.fromNamespaceAndPath")
        //    replace("ResourceLocation", "Identifier")
        //    replace(".location()", ".identifier()")
        //}
        //string {
        //    direction = eval(current.version, ">=1.21.1", "<1.21.11")
        //    replace("new ResourceLocation", "ResourceLocation.fromNamespaceAndPath")
        //}
        //string {
        //    direction = eval(current.version, ">=1.21.11")
        //    replace(".location()", ".identifier()")
        //}
        //string {
        //    direction = eval(current.version, ">=1.21.11")
        //    replace("import net.minecraft.Util;", "import net.minecraft.util.Util;")
        //}
    }
}

java {
    withSourcesJar()
    val gameJava = when {
        stonecutter.eval(stonecutter.current.version, "<=1.20.1") -> 17
        stonecutter.eval(stonecutter.current.version, "<26.1") -> 21
        else -> 25
    }
    sourceCompatibility = JavaVersion.toVersion(gameJava)
    targetCompatibility = JavaVersion.toVersion(gameJava)
}

val publishLoader = when {
    modstitch.isLoom -> "fabric"
    modstitch.isModDevGradleRegular -> "neoforge"
    else -> "forge"
}
val publishVersion = "${modVersionStr}_${releaseChannel}_${publishLoader}_${minecraft}"
val publishDryRun = providers.gradleProperty("publish_dry_run")
    .map { it.equals("true", ignoreCase = true) }
    .orElse(providers.environmentVariable("PUBLISH_DRY_RUN").map { it.equals("true", ignoreCase = true) })
    .orElse(false)

publishMods {
    // Must be set before registering curseforge/modrinth so PublishModTask finalizes the right value
    dryRun.set(publishDryRun)
    version.set(publishVersion)
    displayName.set("Building Wands $modVersionStr - $releaseChannel - $publishLoader - $minecraft")
    changelog.set(providers.environmentVariable("WANDS_CHANGELOG").orElse("Building Wands $modVersionStr"))
    type.set(when (releaseChannel) {
        "release" -> STABLE
        "beta" -> BETA
        "alpha" -> ALPHA
        else -> error("Unknown release_channel: $releaseChannel")
    })

    curseforge {
        projectId.set("363392")
        accessToken.set(providers.environmentVariable("CF_TOKEN"))
        minecraftVersions.add(minecraft)
        clientRequired.set(true)
        serverRequired.set(true)
        requires("cloth-config")
        if (modstitch.isLoom) {
            requires("fabric-api")
            optional("modmenu")
        }
    }
    modrinth {
        projectId.set("XkisZUfp")
        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
        minecraftVersions.add(minecraft)
        requires("cloth-config")
        if (modstitch.isLoom) {
            requires("fabric-api")
            optional("modmenu")
        }
    }
}

tasks.withType<me.modmuss50.mpp.PublishModTask>().configureEach {
    doFirst {
        if (dryRun.get()) {
            val (projectId, mcVersions) = when (val p = platform) {
                is me.modmuss50.mpp.platforms.modrinth.ModrinthOptions -> p.projectId.get() to p.minecraftVersions.get()
                is me.modmuss50.mpp.platforms.curseforge.CurseforgeOptions -> p.projectId.get() to p.minecraftVersions.get()
                else -> "" to emptyList()
            }
            logger.lifecycle("Dry run metadata -> projectId=$projectId, type=${platform.type.get()}, loaders=${platform.modLoaders.get()}, minecraftVersions=$mcVersions")
        }
    }
}

base {
    archivesName.set("BuildingWands_${publishVersion}")
}

tasks.withType<org.gradle.jvm.tasks.Jar> {
    archiveVersion.set("")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

val shadowJarTask = tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    configurations.set(listOf(shade))
    relocate("org.commonmark", "net.nicguzzo.wands.shaded.commonmark")
    relocate("com.twelvemonkeys", "net.nicguzzo.wands.shaded.twelvemonkeys")
    exclude(
        "META-INF/MANIFEST.MF",
        "META-INF/*.SF",
        "META-INF/*.DSA",
        "META-INF/*.RSA",
        "META-INF/services/**",
        "module-info.class",
        "**/module-info.class",
        "META-INF/versions/*/module-info.class"
    )
    if (modstitch.isModDevGradleLegacy) {
        dependsOn(tasks.compileJava)
        from(layout.buildDirectory.dir("mixin")) {
            include("*.refmap.json")
        }
    }
}

afterEvaluate {
    val remapTaskName = when {
        tasks.findByName("remapJar") != null -> "remapJar"
        tasks.findByName("reobfJar") != null -> "reobfJar"
        else -> null
    }
    tasks.named<org.gradle.jvm.tasks.Jar>("jar") {
        archiveClassifier.set("slim")
    }
    if (remapTaskName != null) {
        shadowJarTask.configure {
            archiveClassifier.set("dev-shadow")
        }
        tasks.named(remapTaskName).configure {
            dependsOn(shadowJarTask)
            val getter = listOf("getInputFile", "getInput", "getInputJar")
                .firstNotNullOfOrNull { name ->
                    try { this.javaClass.getMethod(name) } catch (_: NoSuchMethodException) { null }
                } ?: error("Cannot find input file property on ${this.javaClass.name}: ${this.javaClass.methods.map { it.name }.filter { it.contains("Input", ignoreCase = true) }}")
            val inputFileProp = getter.invoke(this) as RegularFileProperty
            inputFileProp.set(shadowJarTask.flatMap { it.archiveFile })
            if (this is org.gradle.jvm.tasks.Jar) {
                archiveClassifier.set("")
            }
        }
    } else {
        shadowJarTask.configure {
            archiveClassifier.set("")
        }
        tasks.named("assemble").configure {
            dependsOn(shadowJarTask)
        }
        publishMods {
            file.set(shadowJarTask.flatMap { it.archiveFile })
        }
    }
}

tasks.matching { it.name == "runClient" }.configureEach {
    doFirst {
        val optionsFile = project.file("run/options.txt")
        if (optionsFile.exists()) {
            val text = optionsFile.readText()
            if (text.contains("startedCleanly:false") || text.contains("preferredGraphicsBackend:\"opengl\"")) {
                optionsFile.writeText(
                    text.replace("startedCleanly:false", "startedCleanly:true")
                        .replace("preferredGraphicsBackend:\"opengl\"", "preferredGraphicsBackend:\"default\"")
                )
            }
        }
    }
}
