package azoth

import azoth.ui.customize.ColorPickerHost
import azoth.ui.customize.PickRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColorPickerHostTest {
    private var first = "#000000"
    private val host = ColorPickerHost()
    private fun openFirst() = host.open(PickRequest("#111111", false) { first = it })

    @Test fun openingASecondPickerGivesTheFirstFieldItsOldColourBack() {
        openFirst()
        first = "#222222" // picked, not confirmed
        host.open(PickRequest("#333333", false) {})
        assertEquals("#111111", first)
    }

    @Test fun okAndDismissLeaveTheFieldAsItIs() {
        for (end in listOf(host::ok, host::dismiss)) {
            openFirst()
            first = "#222222"
            end()
            assertEquals("#222222", first)
            assertNull(host.request)
        }
    }
}
