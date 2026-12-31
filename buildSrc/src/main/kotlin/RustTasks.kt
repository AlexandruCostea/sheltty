import java.io.ByteArrayOutputStream
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations

// Task actions use only their own properties, so the configuration cache works.
abstract class CargoTask : DefaultTask() {
    @get:Inject
    abstract val exec: ExecOperations

    @get:Internal
    abstract val rustDir: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val rustSources: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    protected fun cargo(vararg args: String, ndkDir: String? = null, rustFlags: String? = null) {
        exec.exec {
            workingDir = rustDir.get().asFile
            if (ndkDir != null) environment("ANDROID_NDK_HOME", ndkDir)
            // Takes precedence over RUSTFLAGS and config files; cargo-ndk sets neither.
            if (rustFlags != null) environment("CARGO_ENCODED_RUSTFLAGS", rustFlags)
            commandLine("cargo", *args)
        }
    }
}

abstract class BuildRustAndroid : CargoTask() {
    @get:Input
    abstract val ndkDir: Property<String>

    @get:Input
    abstract val repoDir: Property<String>

    @get:Input
    abstract val cargoHome: Property<String>

    private fun rustc(vararg args: String): String {
        val output = ByteArrayOutputStream()
        exec.exec {
            workingDir = rustDir.get().asFile
            commandLine("rustc", *args)
            standardOutput = output
        }
        return output.toString().trim()
    }

    // Build machine paths must not end up in the .so files, or two builds would differ.
    private fun rustFlags(): String {
        val commit = rustc("-vV").lineSequence()
            .first { it.startsWith("commit-hash: ") }
            .substringAfter(": ")
        // With the rust-src component installed, std paths point into the sysroot.
        val stdSources = "${rustc("--print", "sysroot")}/lib/rustlib/src/rust"
        return listOf(
            "--remap-path-prefix=${cargoHome.get()}=/cargo",
            "--remap-path-prefix=${repoDir.get()}=/sheltty",
            "--remap-path-prefix=$stdSources=/rustc/$commit",
            "-Clink-arg=-Wl,--build-id=none"
        ).joinToString("\u001f")
    }

    @TaskAction
    fun run() {
        outputDir.get().asFile.deleteRecursively()
        cargo(
            "ndk", "--platform", "31", "-t", "arm64-v8a", "-t", "x86_64",
            "-o", outputDir.get().asFile.path,
            "build", "--release", "-p", "sheltty-core",
            ndkDir = ndkDir.get(),
            rustFlags = rustFlags()
        )
    }
}

abstract class GenerateUniffiKotlin : CargoTask() {
    @get:Input
    abstract val hostLibName: Property<String>

    @TaskAction
    fun run() {
        outputDir.get().asFile.deleteRecursively()
        cargo("build", "-p", "sheltty-core")
        cargo(
            "run", "-p", "uniffi-bindgen", "--", "generate",
            "--library", "target/debug/${hostLibName.get()}",
            "--language", "kotlin", "--no-format",
            "--out-dir", outputDir.get().asFile.path
        )
    }
}
