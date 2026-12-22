package com.example.notely

import com.example.notely.sync.drive.driveFileMetadata
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The regression guard for the bug that made Drive sync look like it worked while moving nothing.
 * Drive needs a File resource as the metadata part of a multipart upload; without a parent the file
 * is not in the app data folder, so the next install lists an empty folder and pulls nothing.
 */
class DriveMetadataTest {

    @Test
    fun theUploadMetadataNamesTheFileAndItsParent() {
        val metadata = driveFileMetadata("note-123")
        assertTrue("no name in $metadata", metadata.contains("\"name\":\"note-note-123.json\""))
        assertTrue(
            "no app data folder parent in $metadata, so the upload would never be listed again",
            metadata.contains("\"parents\":[\"appDataFolder\"]")
        )
        assertTrue(metadata.contains("\"mimeType\":\"application/json\""))
    }

    @Test
    fun everyNoteGetsItsOwnName() {
        assertTrue(driveFileMetadata("a") != driveFileMetadata("b"))
        assertTrue(driveFileMetadata("a").contains("note-a.json"))
    }
}
