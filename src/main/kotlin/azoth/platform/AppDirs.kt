package azoth.platform

import java.nio.file.Path

/** Where Azoth keeps its files: `%APPDATA%\Azoth`, or `<home>/AppData/Roaming/Azoth` when APPDATA is not set. */
object AppDirs {
    fun dir(appData: String? = System.getenv("APPDATA"), home: String = System.getProperty("user.home")): Path =
        Path.of(appData ?: "$home/AppData/Roaming", "Azoth")
}
