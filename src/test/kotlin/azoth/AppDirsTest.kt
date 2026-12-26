package azoth

import azoth.platform.AppDirs
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class AppDirsTest {
    @Test fun usesAppData() = assertEquals(Path.of("C:/x/Roaming", "Azoth"), AppDirs.dir("C:/x/Roaming", "C:/Users/u"))

    @Test fun fallsBackToHome() = assertEquals(Path.of("C:/Users/u/AppData/Roaming", "Azoth"), AppDirs.dir(null, "C:/Users/u"))
}
