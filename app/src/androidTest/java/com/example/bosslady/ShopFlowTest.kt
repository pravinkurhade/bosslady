package com.example.bosslady

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.core.content.FileProvider
import androidx.test.espresso.Espresso
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.example.bosslady.data.DraftLine
import com.example.bosslady.data.InvoiceDraft
import com.example.bosslady.domain.DiscountKind
import com.example.bosslady.domain.PaymentMode
import com.example.bosslady.domain.ShopDefaults
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShopFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app: BossLadyApplication
        get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as BossLadyApplication

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Before
    fun resetShop() {
        runBlocking {
            app.repository.clearAll()
            app.repository.saveShop(ShopDefaults.profile)
        }
        rule.waitForIdle()
    }

    @Test
    fun staffCanManageProductsBillsAndAnalytics() {
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        assertHomeTiles()

        click("Shop details")
        rule.onNodeWithText(ShopDefaults.NAME).assertIsDisplayed()
        rule.onNodeWithText("Tathawade", substring = true).assertIsDisplayed()
        rule.onNodeWithText(ShopDefaults.PHONE).assertIsDisplayed()
        typeInto("Phone", "099999 99999", replace = true)
        click("Save")
        reveal("Saved. The next bill uses these details.").assertIsDisplayed()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        click("Products")
        click("Add")
        typeInto("Code", "ER-101")
        typeInto("Price", "499")
        click("Save")
        waitFor("ER-101")
        waitFor("₹499")

        importWorkbook()
        rule.onNodeWithText("Added 1. Updated 1. Skipped 1.").assertIsDisplayed()
        click("OK")
        waitFor("NK-22")
        waitFor("₹450")
        waitFor("₹1,299.50")

        click("ER-101")
        waitForField("450")
        typeInto("Price", "599", replace = true)
        click("Save")
        waitFor("₹599")

        click("Add")
        typeInto("Code", "ZZ-9")
        typeInto("Price", "10")
        click("Save")
        waitFor("ZZ-9")
        val lists = rule.onAllNodes(hasScrollAction())
        if (lists.fetchSemanticsNodes().isNotEmpty()) {
            runCatching { lists[0].performScrollToIndex(2) }
        }
        rule.onNodeWithContentDescription("Delete ZZ-9").performSemanticsAction(SemanticsActions.OnClick)
        click("Delete")
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasContentDescription("Delete ZZ-9")).fetchSemanticsNodes().isEmpty()
        }

        openNewBill()
        rule.onNodeWithText("Scan barcode").assertIsDisplayed()
        tryBarcodeScan()

        enterBillCode("ER-101")
        waitFor("₹599")
        click("₹ off")
        typeInto("Amount", "99999")
        reveal("Discount cannot be more than the subtotal.").assertIsDisplayed()
        click("% off")
        typeInto("Percent", "10")
        reveal("Total ₹539.10").assertIsDisplayed()
        reveal("Discount ₹59.90").assertIsDisplayed()
        click("Save")
        waitFor("BL-0001")
        rule.onNodeWithText("099999 99999").assertIsDisplayed()
        rule.onNodeWithText("₹599").assertIsDisplayed()

        goBack()
        click("Products")
        waitFor("Import Excel")
        click("ER-101")
        waitForField("599")
        typeInto("Price", "700", replace = true)
        click("Save")
        waitFor("₹700")
        click("Bills")
        waitFor("BL-0001")
        click("BL-0001", substring = true)
        waitFor("Total ₹539.10")
        rule.onNodeWithText("₹599").assertIsDisplayed()

        click("Share PDF")
        closeShareSheet()
        waitFor("BL-0001")
        click("Print")
        device.pressBack()
        rule.waitUntil(8_000) { composeReady() }
        waitFor("BL-0001")

        openNewBill()
        enterBillCode("ONEOFF")
        waitFor("Price")
        typeInto("Price", "200")
        clickLast("Add")
        waitFor("ONEOFF")
        enterBillCode("NK-22")
        waitFor("₹1,299.50")
        click("UPI")
        typeInto("Name", "Asha")
        typeInto("Phone", "9876543210")
        click("Save")
        waitFor("BL-0002")
        goBack()
        runBlocking {
            check(app.repository.findProduct("ONEOFF") == null)
            app.repository.saveInvoice(
                InvoiceDraft(
                    lines = listOf(DraftLine("NK-22", 1, 129_950, null)),
                    customerName = "Asha",
                    customerPhone = "98765 43210",
                    discountKind = DiscountKind.NONE,
                    discountInput = 0,
                    payment = PaymentMode.CASH,
                ),
            )
        }

        click("Analytics")
        reveal("Sales").assertIsDisplayed()
        reveal("ER-101").assertIsDisplayed()
        reveal("NK-22").assertIsDisplayed()
        reveal("9876543210").assertIsDisplayed()
        reveal("UPI").assertIsDisplayed()
        reveal("Cash").assertIsDisplayed()
        reveal("Walk-in bills").assertIsDisplayed()
        click("This month")
        reveal("Repeat customers").assertIsDisplayed()
        click("₹")
        reveal("pieces").assertIsDisplayed()

        click("Bills")
        waitFor("BL-0001")
        click("BL-0001", substring = true)
        click("Delete")
        clickLast("Delete")
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("BL-0001", substring = true).fetchSemanticsNodes().isEmpty()
        }

        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        click("Home")
        assertHomeTiles()
    }

    private fun assertHomeTiles() {
        listOf("New bill", "Products", "Bills", "Analytics", "Shop details").forEach { label ->
            val nodes = rule.onAllNodes(hasText(label) and hasClickAction())
            val count = nodes.fetchSemanticsNodes().size
            check(count > 0) { "Missing $label" }
            repeat(count) { index -> nodes[index].assertIsDisplayed() }
        }
    }

    private fun importWorkbook() {
        val dir = File(app.cacheDir, "bills").apply { mkdirs() }
        val file = File(dir, "products.xlsx")
        file.writeBytes(sampleWorkbook())
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val result = Intent().apply {
            data = uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intents.init()
        try {
            Intents.intending(hasAction(Intent.ACTION_OPEN_DOCUMENT)).respondWith(
                Instrumentation.ActivityResult(Activity.RESULT_OK, result),
            )
            click("Import Excel")
            waitFor("Import finished")
        } finally {
            Intents.release()
        }
    }

    private fun tryBarcodeScan() {
        click("Scan barcode")
        Thread.sleep(1_500)
        device.pressBack()
        returnToApp()
        rule.waitForIdle()
        if (rule.onAllNodesWithText("Scan barcode").fetchSemanticsNodes().isEmpty()) {
            openNewBill()
        }
    }

    private fun enterBillCode(code: String) {
        val fieldOpen = rule.onAllNodes(hasSetTextAction() and hasText("Code", substring = true))
            .fetchSemanticsNodes()
            .isNotEmpty()
        if (!fieldOpen) click("Enter code")
        typeInto("Code", code)
        click("Add")
    }

    private fun openNewBill() {
        if (rule.onAllNodes(hasText("Home") and hasClickAction()).fetchSemanticsNodes().isEmpty()) {
            goBack()
        }
        click("Home")
        click("New bill")
    }

    private fun goBack() {
        rule.onNodeWithContentDescription("Back").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun click(label: String, substring: Boolean = false) {
        runCatching { Espresso.closeSoftKeyboard() }
        rule.waitForIdle()
        val matches = rule.onAllNodes(hasText(label, substring = substring) and hasClickAction())
        if (matches.fetchSemanticsNodes().isEmpty()) {
            error("No clickable '$label' in ${device.currentPackageName}")
        }
        val node = matches[0]
        runCatching { node.performScrollTo() }
        node.performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun clickLast(label: String) {
        val nodes = rule.onAllNodes(hasText(label) and hasClickAction())
        val last = nodes.fetchSemanticsNodes().lastIndex
        val node = nodes[last]
        runCatching { node.performScrollTo() }
        node.performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun typeInto(label: String, value: String, replace: Boolean = false) {
        val node = rule.onNode(hasSetTextAction() and hasText(label, substring = true))
        runCatching { node.performScrollTo() }
        if (replace) node.performTextReplacement(value) else node.performTextInput(value)
        runCatching { Espresso.closeSoftKeyboard() }
        rule.waitForIdle()
    }

    private fun reveal(text: String): SemanticsNodeInteraction {
        val nodes = rule.onAllNodesWithText(text, substring = true)
        val node = nodes[0]
        runCatching { node.performScrollTo() }
        return node
    }

    private fun waitFor(text: String) {
        rule.waitUntil(8_000) {
            runCatching {
                rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
    }

    private fun composeReady(): Boolean {
        return runCatching {
            rule.onAllNodesWithText("BL-", substring = true).fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("Boss Lady", substring = true).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
    }

    private fun closeShareSheet() {
        runCatching { rule.waitUntil(4_000) { device.currentPackageName != "com.example.bosslady" } }
        if (device.currentPackageName != "com.example.bosslady") {
            device.pressBack()
        }
        rule.waitUntil(8_000) { composeReady() }
    }

    private fun waitForField(value: String) {
        rule.waitUntil(8_000) {
            rule.onAllNodes(hasSetTextAction() and hasText(value, substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun rotate(orientation: Int) {
        rule.activity.requestedOrientation = orientation
        rule.waitForIdle()
        rule.waitUntil(8_000) {
            rule.onAllNodes(hasText("Home") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodes(hasText("New bill") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun returnToApp() {
        repeat(4) {
            if (device.currentPackageName == "com.example.bosslady") return
            device.pressBack()
            Thread.sleep(400)
        }
        rule.waitForIdle()
    }

    private fun sampleWorkbook(): ByteArray {
        val entries = mapOf(
            "[Content_Types].xml" to "<Types></Types>",
            "xl/sharedStrings.xml" to """
                <sst>
                  <si><t>Code</t></si>
                  <si><t>Price</t></si>
                  <si><t>ER-101</t></si>
                  <si><t>NK-22</t></si>
                  <si><t>BAD</t></si>
                </sst>
            """.trimIndent(),
            "xl/worksheets/sheet1.xml" to """
                <worksheet>
                  <sheetData>
                    <row r="1">
                      <c r="A1" t="s"><v>0</v></c>
                      <c r="B1" t="s"><v>1</v></c>
                    </row>
                    <row r="2">
                      <c r="A2" t="s"><v>2</v></c>
                      <c r="B2"><v>450</v></c>
                    </row>
                    <row r="3">
                      <c r="A3" t="s"><v>3</v></c>
                      <c r="B3"><v>1299.50</v></c>
                    </row>
                    <row r="4">
                      <c r="A4" t="s"><v>4</v></c>
                      <c r="B4" t="s"><v>4</v></c>
                    </row>
                  </sheetData>
                </worksheet>
            """.trimIndent(),
        )
        val output = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(output).use { zip ->
            entries.forEach { (name, xml) ->
                zip.putNextEntry(java.util.zip.ZipEntry(name))
                zip.write(xml.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
