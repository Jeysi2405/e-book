package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookMetadata
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.ManuscriptChapter
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.domain.SourceFormat

/**
 * Generates a rich sample manuscript with realistic typographical, punctuation,
 * spacing, and formatting issues so users can immediately test proofreading,
 * auto-fixing, manual editing, live book preview, and Kindle/Print exports.
 */
object SampleManuscriptFactory {

    fun createSample(preset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9): ManuscriptProject {
        return ManuscriptProject(
            sourceFileName = "The_Clockmakers_Atlas_Draft.docx",
            sourceFormat = SourceFormat.SAMPLE,
            metadata = BookMetadata(
                title = "The Clockmaker's Atlas",
                subtitle = "A Novel of Brass, Ink, and Forgotten Maps",
                author = "Elena Vance",
                publisher = "Harbor & Quill Press",
                isbn = "978-1-964821-04-7",
                language = "en",
                copyrightYear = "2027",
                description = "In a coastal city powered by tide-clocks, a young archivist uncovers a ledger that charts hours lost to the sea."
            ),
            chapters = listOf(
                ManuscriptChapter(
                    title = "Chapter 1: The Brass Ledger",
                    subtitle = "Harbor Ward, Autumn",
                    blocks = listOf(
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "The rain fell over teh harbor bells like silver thread , tapping against the arched windows of the guildhall.Clara waited until the night watchman rounded the corner before unlocking the side door."
                        ),
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "\"You are late,\" said Master Aldous without looking up from his workbench--his brass spectacles catching the amber glow of a oil lamp. \"i thought you had decided to leave the manusript behind.\""
                        ),
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "she brushed rain from her coat and placed the wrapped parcel on the oak table. It was definately heavier than the the other volumes she had carried from the vault,  and its spine smelled faintly of cedar and salt."
                        ),
                        ContentBlock(
                            type = BlockType.SCENE_BREAK,
                            text = "* * *"
                        ),
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "Inside the first folio lay a folded chart that did not match any known coastline. Every latitude line had been inked in copper dust, and in the margins someone had written a single warning: \"Never trust a tide that arrives twice in one evening.\""
                        )
                    )
                ),
                ManuscriptChapter(
                    title = "Chapter 2: Cartography of Hours",
                    subtitle = "The Observatory Tower",
                    blocks = listOf(
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "By dawn the mist had cleared enough to see the great pendulum swinging above the pier. Clara knew she could not seperate the ledger's riddles from the strange chimes that occured every midnight."
                        ),
                        ContentBlock(
                            type = BlockType.SUBHEADING,
                            text = "Notes From the First Watch"
                        ),
                        ContentBlock(
                            type = BlockType.BLOCKQUOTE,
                            text = "When the bell strikes thirteen, the harbor remembers what the clockmakers tried to erase. Recieve the chime with open eyes , or lose the hour forever."
                        ),
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "She copied the coordinates carefully into her notebook becuase thier ink was already fading in the morning light. Dont rush, she reminded herself, for a single misread degree would send the vessel miles off course."
                        )
                    )
                ),
                ManuscriptChapter(
                    title = "Chapter 3: The Midnight Meridian",
                    subtitle = "South Breakwater",
                    blocks = listOf(
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "At eleven-fifty the lantern keepers extinguished the breakwater beacons one by one. A honest sailor would have turned back toward the quay, yet Clara climbed the stone steps toward the meridian arch."
                        ),
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "Beneath the arch, the brass compass in her palm spun slowly and and settled due east--straight into the fog where the missing lighthouse had stood forty years before."
                        ),
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "THe gears inside the tower began to turn with a low resonant hum, and for the first time in a generation, the harbor clock struck an hour no calendar had ever printed."
                        )
                    )
                )
            ),
            formatSettings = preset.defaultSettings()
        )
    }
}
