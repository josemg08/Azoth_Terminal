package azoth

import azoth.platform.WindowsPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PlatformTest {
    @Test fun windowsAppDirEndsWithAzoth() = assertEquals("Azoth", WindowsPlatform.appDir().fileName.toString())

    @Test fun noWindowHandleMeansNoDarkBar() = assertFalse(WindowsPlatform.darkTitleBar(0L))

    @Test fun fakeKeepsCommandUnchanged() = assertEquals(listOf("fakesh"), FakePlatform().withCwdHook(FakePlatform().shellCommand()).command)
}
