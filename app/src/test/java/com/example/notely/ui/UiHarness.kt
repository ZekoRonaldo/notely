package com.example.notely.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import java.io.File
import androidx.compose.ui.test.onAllNodesWithContentDescription

/** Writes what the test actually rendered to build/ui-screenshots, so a claim has a picture. */
fun ComposeContentTestRule.saveScreenshot(name: String) {
    val dir = File("build/ui-screenshots").apply { mkdirs() }
    val bitmap = onRoot().captureToImage().asAndroidBitmap()
    File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}

/** How many nodes on screen carry this exact text, for waitUntil assertions. */
fun ComposeContentTestRule.countWithText(text: String): Int =
    this.onAllNodes(hasText(text)).fetchSemanticsNodes().size

/** Cards merge their contents into one node, so a card is found by its content description. */
fun ComposeContentTestRule.countWithDescription(text: String): Int =
    this.onAllNodesWithContentDescription(text, substring = true).fetchSemanticsNodes().size
