package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.IssueSeverity
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.ProofreadIssue

/**
 * Offline publishing proofreader that detects and repairs typographical errors,
 * repeated words, spacing defects, capitalization/article mistakes, and book
 * typography issues (smart quotes, em-dashes, ellipses).
 */
object ProofreadingEngine {

    private val wordRegex = Regex("\\b[A-Za-z]+\\b")
    private val repeatedWordRegex = Regex("\\b([A-Za-z]{2,})\\s+(\\1)\\b", RegexOption.IGNORE_CASE)
    private val multiSpaceRegex = Regex(" {2,}")
    private val spaceBeforePunctRegex = Regex(" +([,.;:!?])")
    private val missingSpaceAfterSentenceRegex = Regex("(?<=[a-z])([.!?])([A-Z][a-z])")
    private val missingSpaceAfterCommaRegex = Regex("(?<=[A-Za-z])([,;])([A-Za-z])")
    private val doubleCapRegex = Regex("\\b([A-Z]{2})([a-z]{1,})\\b")
    private val standaloneLowerIRegex = Regex("(?<=^|[\\s(\\[“\"‘'])i(?=$|[\\s,.;:!?)\"”'’])")
    private val doubleHyphenRegex = Regex("(?<![-–—])---?(?![-–—])")
    private val tripleDotRegex = Regex("\\.{3}")
    private val duplicatePunctRegex = Regex("([,;!?])\\1+")
    private val articleARegex = Regex("\\b([Aa])\\s+([A-Za-z]{2,})\\b")
    private val articleAnRegex = Regex("\\b([Aa]n)\\s+([A-Za-z]{2,})\\b")
    private val sentenceLowerStartRegex = Regex("(?<=[.!?])\\s+([a-z])")

    private val allowedRepeatedWords = setOf("had", "that", "is", "buffalo", "very")

    private val abbreviationsEndingDot = setOf(
        "mr.", "mrs.", "ms.", "dr.", "prof.", "st.", "jr.", "sr.", "vs.", "etc.", "e.g.", "i.e.", "fig.", "no.", "vol.", "ch."
    )

    private val vowelSoundExceptionsForA = setOf(
        "uni", "use", "usu", "uti", "eu", "one", "once", "ubiq", "uran", "urol", "utop", "ukulel"
    )

    private val silentHWords = setOf(
        "hour", "hours", "hourly", "hourglass", "honest", "honestly", "honesty",
        "honor", "honors", "honored", "honorable", "honour", "honours", "honourable",
        "heir", "heirs", "heiress", "heirloom", "herb", "herbs", "herbal", "homage"
    )

    private val doubleCapAllowList = setOf(
        "PhD", "GHz", "MHz", "KHz", "MBps", "GBps", "IOs", "IDs", "OKs", "TVs", "PCs", "CDs", "DVDs", "PDFs", "URLs", "APIs"
    )

    // Unambiguous high-frequency English & manuscript misspellings + missing apostrophes
    private val typoDictionary: Map<String, String> = mapOf(
        "teh" to "the",
        "hte" to "the",
        "adn" to "and",
        "nad" to "and",
        "taht" to "that",
        "tath" to "that",
        "waht" to "what",
        "whta" to "what",
        "wich" to "which",
        "whcih" to "which",
        "tihs" to "this",
        "htis" to "this",
        "wiht" to "with",
        "wtih" to "with",
        "fo" to "of",
        "fro" to "for",
        "ahve" to "have",
        "hvae" to "have",
        "jsut" to "just",
        "konw" to "know",
        "knwo" to "know",
        "liek" to "like",
        "maek" to "make",
        "mkae" to "make",
        "amke" to "make",
        "nwo" to "now",
        "owrk" to "work",
        "wrok" to "work",
        "peopel" to "people",
        "pople" to "people",
        "shoudl" to "should",
        "woudl" to "would",
        "coudl" to "could",
        "soem" to "some",
        "tiem" to "time",
        "yuo" to "you",
        "abotu" to "about",
        "abuot" to "about",
        "agin" to "again",
        "alwyas" to "always",
        "anoter" to "another",
        "aroudn" to "around",
        "bakc" to "back",
        "beacuse" to "because",
        "becuase" to "because",
        "becasue" to "because",
        "befor" to "before",
        "betwen" to "between",
        "buisness" to "business",
        "chaneg" to "change",
        "charcter" to "character",
        "childern" to "children",
        "chpater" to "chapter",
        "chaptr" to "chapter",
        "comapny" to "company",
        "compleet" to "complete",
        "contian" to "contain",
        "countires" to "countries",
        "decison" to "decision",
        "develp" to "develop",
        "difficul" to "difficult",
        "diffrent" to "different",
        "documnet" to "document",
        "duirng" to "during",
        "eveyr" to "every",
        "exmaple" to "example",
        "fmaily" to "family",
        "frist" to "first",
        "gerat" to "great",
        "gropu" to "group",
        "heigth" to "height",
        "histroy" to "history",
        "hwere" to "where",
        "improtant" to "important",
        "infomation" to "information",
        "interset" to "interest",
        "littel" to "little",
        "locaton" to "location",
        "manusript" to "manuscript",
        "manuscrpt" to "manuscript",
        "mornign" to "morning",
        "mvoe" to "move",
        "naem" to "name",
        "nmae" to "name",
        "numebr" to "number",
        "ohter" to "other",
        "opne" to "open",
        "orignal" to "original",
        "origional" to "original",
        "papaer" to "paper",
        "paragrahp" to "paragraph",
        "particualr" to "particular",
        "perosn" to "person",
        "piture" to "picture",
        "palce" to "place",
        "poitn" to "point",
        "porblem" to "problem",
        "probelm" to "problem",
        "prouduct" to "product",
        "pubilsh" to "publish",
        "publsihing" to "publishing",
        "queston" to "question",
        "qutie" to "quite",
        "raed" to "read",
        "resutl" to "result",
        "rigth" to "right",
        "scool" to "school",
        "servcie" to "service",
        "sevral" to "several",
        "shwo" to "show",
        "somthing" to "something",
        "speical" to "special",
        "stroy" to "story",
        "stduy" to "study",
        "sytem" to "system",
        "tabel" to "table",
        "tkae" to "take",
        "tahn" to "than",
        "tahnk" to "thank",
        "themselfs" to "themselves",
        "theri" to "their",
        "thier" to "their",
        "thign" to "thing",
        "thnik" to "think",
        "thougth" to "thought",
        "throught" to "through",
        "togther" to "together",
        "todya" to "today",
        "trun" to "turn",
        "undre" to "under",
        "untli" to "until",
        "untill" to "until",
        "usally" to "usually",
        "usualy" to "usually",
        "vrey" to "very",
        "wlak" to "walk",
        "wnat" to "want",
        "wolrd" to "world",
        "wrold" to "world",
        "yera" to "year",
        "yestrday" to "yesterday",
        "tothe" to "to the",
        "inthe" to "in the",
        "ofthe" to "of the",
        "andthe" to "and the",
        "alot" to "a lot",
        "accomodate" to "accommodate",
        "acheive" to "achieve",
        "accross" to "across",
        "adress" to "address",
        "aggresive" to "aggressive",
        "apparant" to "apparent",
        "appearence" to "appearance",
        "arguement" to "argument",
        "assassinate" to "assassinate", // guarded below
        "basicly" to "basically",
        "begining" to "beginning",
        "beleive" to "believe",
        "belive" to "believe",
        "bizzare" to "bizarre",
        "calender" to "calendar",
        "carribean" to "Caribbean",
        "cemetary" to "cemetery",
        "collegue" to "colleague",
        "comming" to "coming",
        "commited" to "committed",
        "commitee" to "committee",
        "completly" to "completely",
        "concious" to "conscious",
        "curiousity" to "curiosity",
        "definately" to "definitely",
        "definatly" to "definitely",
        "definitly" to "definitely",
        "dilema" to "dilemma",
        "disapear" to "disappear",
        "disapoint" to "disappoint",
        "ecstacy" to "ecstasy",
        "embarass" to "embarrass",
        "enviroment" to "environment",
        "existance" to "existence",
        "experiance" to "experience",
        "familar" to "familiar",
        "finaly" to "finally",
        "florescent" to "fluorescent",
        "foriegn" to "foreign",
        "fourty" to "forty",
        "foward" to "forward",
        "freind" to "friend",
        "futher" to "further",
        "goverment" to "government",
        "grammer" to "grammar",
        "gaurd" to "guard",
        "happend" to "happened",
        "harrass" to "harass",
        "humourous" to "humorous",
        "idiosyncracy" to "idiosyncrasy",
        "immediatly" to "immediately",
        "incidently" to "incidentally",
        "independant" to "independent",
        "interupt" to "interrupt",
        "intresting" to "interesting",
        "irresistable" to "irresistible",
        "knowlege" to "knowledge",
        "langauge" to "language",
        "liason" to "liaison",
        "libary" to "library",
        "lollypop" to "lollipop",
        "maintenence" to "maintenance",
        "milenium" to "millennium",
        "millenium" to "millennium",
        "mispell" to "misspell",
        "neccessary" to "necessary",
        "necesary" to "necessary",
        "noticable" to "noticeable",
        "ocasion" to "occasion",
        "occassion" to "occasion",
        "occured" to "occurred",
        "occurence" to "occurrence",
        "occuring" to "occurring",
        "parrallel" to "parallel",
        "persistant" to "persistent",
        "peice" to "piece",
        "posession" to "possession",
        "prefered" to "preferred",
        "priviledge" to "privilege",
        "probablly" to "probably",
        "proffessional" to "professional",
        "publically" to "publicly",
        "realy" to "really",
        "recieve" to "receive",
        "recieved" to "received",
        "recieving" to "receiving",
        "recomend" to "recommend",
        "refered" to "referred",
        "religous" to "religious",
        "rememeber" to "remember",
        "repitition" to "repetition",
        "restaraunt" to "restaurant",
        "rythm" to "rhythm",
        "scedule" to "schedule",
        "seige" to "siege",
        "sentance" to "sentence",
        "seperate" to "separate",
        "seperated" to "separated",
        "seperately" to "separately",
        "similiar" to "similar",
        "sincerly" to "sincerely",
        "speach" to "speech",
        "sucessful" to "successful",
        "sucess" to "success",
        "suprise" to "surprise",
        "suprised" to "surprised",
        "tatoo" to "tattoo",
        "tendancy" to "tendency",
        "therefor" to "therefore",
        "threshhold" to "threshold",
        "tommorow" to "tomorrow",
        "tomorow" to "tomorrow",
        "tounge" to "tongue",
        "truely" to "truly",
        "unfortunatly" to "unfortunately",
        "vacume" to "vacuum",
        "wether" to "whether",
        "wierd" to "weird",
        "writting" to "writing",
        "wroted" to "wrote",
        "yeild" to "yield",
        // Missing apostrophe contractions
        "dont" to "don't",
        "doesnt" to "doesn't",
        "didnt" to "didn't",
        "cant" to "can't",
        "wont" to "won't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "wasnt" to "wasn't",
        "werent" to "weren't",
        "hasnt" to "hasn't",
        "havent" to "haven't",
        "hadnt" to "hadn't",
        "couldnt" to "couldn't",
        "wouldnt" to "wouldn't",
        "shouldnt" to "shouldn't",
        "theyre" to "they're",
        "youre" to "you're",
        "youve" to "you've",
        "theyve" to "they've",
        "weve" to "we've",
        "im" to "I'm",
        "ive" to "I've",
        "thats" to "that's",
        "whats" to "what's",
        "whos" to "who's",
        "theres" to "there's",
        "heres" to "here's"
    ).filterKeys { it != "assassinate" }

    fun scanManuscript(project: ManuscriptProject): List<ProofreadIssue> {
        val issues = mutableListOf<ProofreadIssue>()
        val useSmartQuotes = project.formatSettings.useSmartTypography

        project.chapters.forEachIndexed { chapterIndex, chapter ->
            chapter.blocks.forEachIndexed { blockIndex, block ->
                if (block.type == BlockType.SCENE_BREAK || block.text.isBlank()) return@forEachIndexed
                val blockIssues = scanBlock(
                    text = block.text,
                    chapterId = chapter.id,
                    chapterTitle = chapter.title,
                    chapterIndex = chapterIndex,
                    blockId = block.id,
                    blockIndex = blockIndex,
                    useSmartTypography = useSmartQuotes
                ).filterNot { it.stableKey in project.ignoredIssueKeys }

                issues.addAll(blockIssues)
            }
        }
        return issues
    }

    internal fun scanBlock(
        text: String,
        chapterId: String,
        chapterTitle: String,
        chapterIndex: Int,
        blockId: String,
        blockIndex: Int,
        useSmartTypography: Boolean
    ): List<ProofreadIssue> {
        val found = mutableListOf<ProofreadIssue>()

        fun addIssue(
            start: Int,
            end: Int,
            replacement: String,
            category: IssueCategory,
            severity: IssueSeverity,
            title: String,
            explanation: String,
            ruleId: String
        ) {
            if (start < 0 || end > text.length || start >= end) return
            val original = text.substring(start, end)
            if (original == replacement) return
            val beforeStart = (start - 26).coerceAtLeast(0)
            val afterEnd = (end + 26).coerceAtMost(text.length)
            val stableKey = "$chapterId:$blockId:$ruleId:$original:$start"
            found.add(
                ProofreadIssue(
                    id = "$stableKey:${found.size}",
                    stableKey = "$chapterId:$blockId:$ruleId:$original",
                    chapterId = chapterId,
                    chapterTitle = chapterTitle,
                    chapterIndex = chapterIndex,
                    blockId = blockId,
                    blockIndex = blockIndex,
                    startIndex = start,
                    endIndex = end,
                    originalText = original,
                    replacementText = replacement,
                    category = category,
                    severity = severity,
                    title = title,
                    explanation = explanation,
                    contextBefore = text.substring(beforeStart, start),
                    contextAfter = text.substring(end, afterEnd),
                    ruleId = ruleId
                )
            )
        }

        // 1. Dictionary typos & missing apostrophes
        for (match in wordRegex.findAll(text)) {
            val word = match.value
            val lower = word.lowercase()
            val fixedBase = typoDictionary[lower] ?: continue
            val replacement = preserveCase(word, fixedBase)
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = replacement,
                category = IssueCategory.TYPO,
                severity = IssueSeverity.HIGH,
                title = "Typo: \"$word\" → \"$replacement\"",
                explanation = "Common spelling or typographical error.",
                ruleId = "typo_$lower"
            )
        }

        // 2. Repeated consecutive words
        for (match in repeatedWordRegex.findAll(text)) {
            val firstWord = match.groupValues[1]
            if (firstWord.lowercase() in allowedRepeatedWords) continue
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = firstWord,
                category = IssueCategory.REPEATED,
                severity = IssueSeverity.HIGH,
                title = "Repeated word: \"${match.value}\"",
                explanation = "Duplicate consecutive word detected.",
                ruleId = "repeat_${firstWord.lowercase()}"
            )
        }

        // 3. Double capitals at word start ("THe" -> "The")
        for (match in doubleCapRegex.findAll(text)) {
            val word = match.value
            if (word in doubleCapAllowList) continue
            if (word.length == 3 && word.endsWith('s')) continue
            val fixed = word[0].uppercaseChar() + word.substring(1).lowercase()
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = fixed,
                category = IssueCategory.GRAMMAR,
                severity = IssueSeverity.MEDIUM,
                title = "Accidental caps: \"$word\" → \"$fixed\"",
                explanation = "Two uppercase letters at the beginning of a word.",
                ruleId = "double_cap"
            )
        }

        // 4. Standalone lowercase pronoun "i"
        for (match in standaloneLowerIRegex.findAll(text)) {
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = "I",
                category = IssueCategory.GRAMMAR,
                severity = IssueSeverity.HIGH,
                title = "Capitalize pronoun \"I\"",
                explanation = "The standalone pronoun \"I\" should always be capitalized.",
                ruleId = "pronoun_i"
            )
        }

        // 5. Lowercase start of paragraph
        val firstLetterIndex = text.indexOfFirst { it.isLetter() }
        if (firstLetterIndex in 0..2 && text[firstLetterIndex].isLowerCase()) {
            val prefix = text.substring(0, firstLetterIndex)
            if (prefix.all { it == '"' || it == '“' || it == '\'' || it == '‘' || it == '(' }) {
                addIssue(
                    start = firstLetterIndex,
                    end = firstLetterIndex + 1,
                    replacement = text[firstLetterIndex].uppercase(),
                    category = IssueCategory.GRAMMAR,
                    severity = IssueSeverity.MEDIUM,
                    title = "Capitalize paragraph start",
                    explanation = "Paragraphs should start with an uppercase letter.",
                    ruleId = "para_start_cap"
                )
            }
        }

        // 6. Lowercase start after sentence end
        for (match in sentenceLowerStartRegex.findAll(text)) {
            val letterGroup = match.groups[1] ?: continue
            val precedingToken = extractPrecedingToken(text, match.range.first)
            if (precedingToken.lowercase() in abbreviationsEndingDot) continue
            val ch = letterGroup.value
            addIssue(
                start = letterGroup.range.first,
                end = letterGroup.range.last + 1,
                replacement = ch.uppercase(),
                category = IssueCategory.GRAMMAR,
                severity = IssueSeverity.MEDIUM,
                title = "Capitalize sentence start",
                explanation = "New sentences should begin with a capital letter.",
                ruleId = "sentence_start_cap"
            )
        }

        // 7. Indefinite article a / an mismatches
        for (match in articleARegex.findAll(text)) {
            val article = match.groupValues[1]
            val nextWord = match.groupValues[2]
            val nextLower = nextWord.lowercase()
            val needsAn = (nextLower[0] in "aeiou" && vowelSoundExceptionsForA.none { nextLower.startsWith(it) }) ||
                nextLower in silentHWords
            if (needsAn) {
                val fixedArticle = if (article[0].isUpperCase()) "An" else "an"
                addIssue(
                    start = match.range.first,
                    end = match.range.last + 1,
                    replacement = "$fixedArticle $nextWord",
                    category = IssueCategory.GRAMMAR,
                    severity = IssueSeverity.MEDIUM,
                    title = "Use \"$fixedArticle\" before \"$nextWord\"",
                    explanation = "Use \"an\" before vowel sounds.",
                    ruleId = "article_a_to_an"
                )
            }
        }
        for (match in articleAnRegex.findAll(text)) {
            val article = match.groupValues[1]
            val nextWord = match.groupValues[2]
            val nextLower = nextWord.lowercase()
            val isConsonantSound = nextLower[0] !in "aeiou" && nextLower !in silentHWords && !nextWord.all { it.isUpperCase() }
            if (isConsonantSound) {
                val fixedArticle = if (article[0].isUpperCase()) "A" else "a"
                addIssue(
                    start = match.range.first,
                    end = match.range.last + 1,
                    replacement = "$fixedArticle $nextWord",
                    category = IssueCategory.GRAMMAR,
                    severity = IssueSeverity.MEDIUM,
                    title = "Use \"$fixedArticle\" before \"$nextWord\"",
                    explanation = "Use \"a\" before consonant sounds.",
                    ruleId = "article_an_to_a"
                )
            }
        }

        // 8. Spacing issues
        for (match in multiSpaceRegex.findAll(text)) {
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = " ",
                category = IssueCategory.SPACING,
                severity = IssueSeverity.MEDIUM,
                title = "Extra spaces",
                explanation = "Collapse multiple consecutive spaces into a single space for clean book justification.",
                ruleId = "multi_space"
            )
        }
        for (match in spaceBeforePunctRegex.findAll(text)) {
            val punct = match.groupValues[1]
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = punct,
                category = IssueCategory.SPACING,
                severity = IssueSeverity.MEDIUM,
                title = "Space before \"$punct\"",
                explanation = "Remove stray space before punctuation.",
                ruleId = "space_before_punct"
            )
        }
        for (match in missingSpaceAfterSentenceRegex.findAll(text)) {
            val punct = match.groupValues[1]
            val nextWord = match.groupValues[2]
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = "$punct $nextWord",
                category = IssueCategory.SPACING,
                severity = IssueSeverity.HIGH,
                title = "Missing space after \"$punct\"",
                explanation = "Insert a space between sentences.",
                ruleId = "missing_space_sentence"
            )
        }
        for (match in missingSpaceAfterCommaRegex.findAll(text)) {
            val punct = match.groupValues[1]
            val nextChar = match.groupValues[2]
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = "$punct $nextChar",
                category = IssueCategory.SPACING,
                severity = IssueSeverity.HIGH,
                title = "Missing space after \"$punct\"",
                explanation = "Insert a space after \"$punct\".",
                ruleId = "missing_space_comma"
            )
        }

        // 9. Duplicate punctuation
        for (match in duplicatePunctRegex.findAll(text)) {
            val single = match.groupValues[1]
            addIssue(
                start = match.range.first,
                end = match.range.last + 1,
                replacement = single,
                category = IssueCategory.PUNCTUATION,
                severity = IssueSeverity.MEDIUM,
                title = "Duplicate punctuation \"${match.value}\"",
                explanation = "Standard publishing style avoids repeated punctuation marks.",
                ruleId = "dup_punct"
            )
        }

        // 10. Publishing typography (em-dash, ellipsis, curly book quotes)
        if (useSmartTypography) {
            for (match in doubleHyphenRegex.findAll(text)) {
                addIssue(
                    start = match.range.first,
                    end = match.range.last + 1,
                    replacement = "—",
                    category = IssueCategory.PUNCTUATION,
                    severity = IssueSeverity.LOW,
                    title = "Convert \"${match.value}\" to em-dash (—)",
                    explanation = "Published books use typographic em-dashes instead of double hyphens.",
                    ruleId = "em_dash"
                )
            }
            for (match in tripleDotRegex.findAll(text)) {
                addIssue(
                    start = match.range.first,
                    end = match.range.last + 1,
                    replacement = "…",
                    category = IssueCategory.PUNCTUATION,
                    severity = IssueSeverity.LOW,
                    title = "Convert \"...\" to ellipsis (…)",
                    explanation = "Use a single typographic ellipsis character so line wrapping cannot split dots.",
                    ruleId = "ellipsis"
                )
            }
            // Straight double quotes -> curly opening/closing quotes
            text.forEachIndexed { idx, ch ->
                if (ch == '"') {
                    val prev = text.getOrNull(idx - 1)
                    val isOpening = prev == null || prev.isWhitespace() || prev in "([{\u2014–-"
                    val curly = if (isOpening) "“" else "”"
                    addIssue(
                        start = idx,
                        end = idx + 1,
                        replacement = curly,
                        category = IssueCategory.PUNCTUATION,
                        severity = IssueSeverity.LOW,
                        title = "Convert straight quote to curly ($curly)",
                        explanation = "Use typographic book quotation marks for Kindle and print publishing.",
                        ruleId = "smart_dquote"
                    )
                } else if (ch == '\'') {
                    val prev = text.getOrNull(idx - 1)
                    val next = text.getOrNull(idx + 1)
                    val isOpening = (prev == null || prev.isWhitespace() || prev in "([{\u201C\"") &&
                        (next != null && next.isLetter())
                    val curly = if (isOpening) "‘" else "’"
                    addIssue(
                        start = idx,
                        end = idx + 1,
                        replacement = curly,
                        category = IssueCategory.PUNCTUATION,
                        severity = IssueSeverity.LOW,
                        title = "Convert straight apostrophe/quote ($curly)",
                        explanation = "Use typographic apostrophes and single quotes for publishing quality.",
                        ruleId = "smart_squote"
                    )
                }
            }
        }

        // Deduplicate overlapping ranges, keeping highest severity then earliest start
        return resolveOverlaps(found)
    }

    fun applySingleIssue(project: ManuscriptProject, issue: ProofreadIssue): ManuscriptProject {
        val updatedChapters = project.chapters.map { chapter ->
            if (chapter.id != issue.chapterId) return@map chapter
            chapter.copy(
                blocks = chapter.blocks.map { block ->
                    if (block.id != issue.blockId) return@map block
                    if (issue.startIndex < 0 || issue.endIndex > block.text.length) return@map block
                    if (block.text.substring(issue.startIndex, issue.endIndex) != issue.originalText) {
                        return@map block
                    }
                    val newText = block.text.replaceRange(
                        issue.startIndex,
                        issue.endIndex,
                        issue.replacementText
                    )
                    block.copy(text = newText)
                }
            )
        }
        return project.copy(
            chapters = updatedChapters,
            fixedIssueCount = project.fixedIssueCount + 1,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    fun ignoreIssue(project: ManuscriptProject, issue: ProofreadIssue): ManuscriptProject {
        return project.copy(
            ignoredIssueKeys = project.ignoredIssueKeys + issue.stableKey,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    /**
     * Applies all active issues (optionally filtered by category) cleanly across
     * multiple convergence passes so fixing a typo like "dont" -> "don't" also
     * upgrades its apostrophe to typographic curly when smart typography is enabled.
     */
    fun fixAllIssues(
        project: ManuscriptProject,
        categoryFilter: IssueCategory? = null
    ): Pair<ManuscriptProject, Int> {
        var current = project
        var totalFixed = 0

        repeat(3) {
            val issues = scanManuscript(current).let { all ->
                if (categoryFilter == null) all else all.filter { it.category == categoryFilter }
            }
            if (issues.isEmpty()) return current to totalFixed

            val grouped = issues.groupBy { it.chapterId to it.blockId }
            var passFixes = 0
            val nextChapters = current.chapters.map { chapter ->
                chapter.copy(
                    blocks = chapter.blocks.map { block ->
                        val blockIssues = grouped[chapter.id to block.id]
                            ?.sortedByDescending { it.startIndex }
                            ?: return@map block
                        var text = block.text
                        for (issue in blockIssues) {
                            if (
                                issue.startIndex >= 0 &&
                                issue.endIndex <= text.length &&
                                text.substring(issue.startIndex, issue.endIndex) == issue.originalText
                            ) {
                                text = text.replaceRange(issue.startIndex, issue.endIndex, issue.replacementText)
                                passFixes++
                            }
                        }
                        block.copy(text = text)
                    }
                )
            }

            if (passFixes == 0) return current to totalFixed
            totalFixed += passFixes
            current = current.copy(
                chapters = nextChapters,
                fixedIssueCount = current.fixedIssueCount + passFixes,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }

        return current to totalFixed
    }

    private fun resolveOverlaps(issues: List<ProofreadIssue>): List<ProofreadIssue> {
        val sorted = issues.sortedWith(
            compareBy<ProofreadIssue> { it.startIndex }
                .thenBy { it.severity.ordinal }
                .thenByDescending { it.endIndex - it.startIndex }
        )
        val kept = mutableListOf<ProofreadIssue>()
        var lastEnd = -1
        for (issue in sorted) {
            if (issue.startIndex >= lastEnd) {
                kept.add(issue)
                lastEnd = issue.endIndex
            }
        }
        return kept
    }

    private fun preserveCase(original: String, replacement: String): String {
        if (replacement.startsWith("I'")) {
            return if (original.length >= 2 && original.all { it.isUpperCase() }) {
                replacement.uppercase()
            } else {
                replacement
            }
        }
        return when {
            original.length > 1 && original.all { it.isUpperCase() } -> replacement.uppercase()
            original.firstOrNull()?.isUpperCase() == true ->
                replacement.replaceFirstChar { it.uppercaseChar() }
            else -> replacement
        }
    }

    private fun extractPrecedingToken(text: String, endExclusive: Int): String {
        var i = endExclusive - 1
        while (i >= 0 && !text[i].isWhitespace()) i--
        return text.substring((i + 1).coerceAtLeast(0), endExclusive)
    }
}
