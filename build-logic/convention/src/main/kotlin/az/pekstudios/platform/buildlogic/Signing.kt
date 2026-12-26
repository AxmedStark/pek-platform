package az.pekstudios.platform.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Project
import java.io.File

const val RELEASE_SIGNING_CONFIG = "release"

/** Every app has its own names: `MYAPP_KEYSTORE_FILE` for a project called MyApp. */
private class SigningKeys(projectName: String) {
    private val prefix = projectName.uppercase()
    val storeFile = "${prefix}_KEYSTORE_FILE"
    val storePassword = "${prefix}_KEYSTORE_PASSWORD"
    val keyAlias = "${prefix}_KEY_ALIAS"
    val keyPassword = "${prefix}_KEY_PASSWORD"
}

/**
 * Release signing, resolved from the environment or secrets.properties.
 *
 * Nothing secret is committed: CI exports the four variables and materialises the
 * keystore from an encrypted secret; locally they live in gitignored files. When
 * the credentials are absent the signing config is simply not created, so
 * `assembleProdRelease` still produces an (unsigned) artifact for verification
 * rather than failing the whole build on a developer machine.
 *
 * @return true when a usable signing config was registered.
 */
internal fun Project.configureReleaseSigning(extension: ApplicationExtension): Boolean {
    val secrets = readSecrets()
    val keys = SigningKeys(rootProject.name)

    val keystore = findKeystore(secrets[keys.storeFile], keys) ?: return false

    extension.signingConfigs.create(RELEASE_SIGNING_CONFIG) {
        storeFile = keystore
        storePassword = secrets.require(keys.storePassword)
        keyAlias = secrets.require(keys.keyAlias)
        keyPassword = secrets.require(keys.keyPassword)
    }
    return true
}

private fun Project.findKeystore(path: String, keys: SigningKeys): File? {
    if (path.isEmpty()) {
        logger.info("${rootProject.name}: no release keystore configured; release builds will be unsigned.")
        return null
    }

    val keystore = listOf(file(path), rootProject.file(path)).firstOrNull { it.exists() }
    if (keystore == null) {
        logger.warn(
            "${rootProject.name}: ${keys.storeFile} points at '$path' but no such file exists. " +
                "Release builds will be unsigned.",
        )
    }
    return keystore
}
