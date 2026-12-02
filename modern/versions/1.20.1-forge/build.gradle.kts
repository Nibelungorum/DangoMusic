import net.fabricmc.loom.api.LoomGradleExtensionAPI

extensions.configure<LoomGradleExtensionAPI> {
    mixin {
        useLegacyMixinAp.set(false)
    }
}

tasks.withType<Jar>().configureEach {
    manifest.attributes["MixinConfigs"] = "dangomusic-forge.mixins.json"
}
