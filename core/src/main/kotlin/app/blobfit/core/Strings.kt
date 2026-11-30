package app.blobfit.core

enum class Lang(val code: String, val label: String) { EN("en", "ENGLISH"), DE("de", "DEUTSCH") }

/**
 * Every text on screen, in English and German. To add a language, add a value to [Lang]
 * and one more argument to [t] calls (or move this table to files).
 * The pixel font is uppercase, so texts are written in capitals.
 */
object L {
    var lang = Lang.EN
    val de get() = lang == Lang.DE
    private fun t(en: String, de: String) = if (this.de) de else en

    // General
    val ok get() = "OK"
    val on get() = t("ON", "AN")
    val off get() = t("OFF", "AUS")
    val save get() = t("SAVE", "SPEICHERN")
    val next get() = t("NEXT", "WEITER")
    val start get() = t("START", "LOS")
    val pick get() = t("PICK", "WÄHLEN")
    val kg get() = "KG"
    val reps get() = t("REPS", "WDH")
    val min get() = "MIN"
    val sec get() = t("SEC", "SEK")
    /** Stepper label for the help kg on assisted machines. */
    val assistKg get() = t("HELP KG", "HILFE KG")
    val stepKg get() = t("STEP KG", "SCHRITT KG")
    val assistHelp get() = t("LESS HELP KG = STRONGER. AT THE TOP OF THE RANGE THE HELP GOES DOWN.",
        "WENIGER HILFE KG = STÄRKER. AM ENDE DES BEREICHS SINKT DIE HILFE.")
    val weeks get() = t("WEEKS", "WOCHEN")
    val lv get() = "LV"
    fun level(n: Int) = "LEVEL $n!"

    // Home
    val hatchMe get() = t("TRAIN TO HATCH ME", "TRAINIER, ICH SCHLÜPFE")
    val continueWorkout get() = t("CONTINUE WORKOUT", "TRAINING FORTSETZEN")
    val startFree get() = t("START FREE WORKOUT", "FREIES TRAINING")
    fun startRoutine(name: String) = t("START $name", "$name STARTEN")
    val freeSwitch get() = t("${Font.LEFT} FREE    SWITCH ${Font.RIGHT}", "${Font.LEFT} FREI    WECHSELN ${Font.RIGHT}")
    val freeOnly get() = t("${Font.LEFT} FREE WORKOUT", "${Font.LEFT} FREIES TRAINING")
    val homeHint get() = t("* SETTINGS    # STATS", "* OPTIONEN    # STATISTIK")

    // Set screen
    fun setOf(n: Int, m: Int) = t("SET $n OF $m", "SATZ $n VON $m")
    fun set(n: Int) = t("SET $n", "SATZ $n")
    fun setShort(n: Int, m: Int) = t("SET $n/$m", "SATZ $n/$m")
    val superset get() = t("SUPERSET", "SUPERSATZ")
    val newHowTo get() = t("NEW? * HOW TO", "NEU? * ANLEITUNG")
    val moreThanLast get() = t("${Font.UP} MORE THAN LAST TIME", "${Font.UP} MEHR ALS LETZTES MAL")
    val setHint get() = t("OK DONE   * MENU", "OK FERTIG   * MENÜ")
    val freeWorkout get() = t("FREE WORKOUT", "FREIES TRAINING")
    val pickExercise get() = t("PICK AN EXERCISE", "ÜBUNG WÄHLEN")

    // Rest
    val rest get() = t("REST", "PAUSE")
    val nextUp get() = t("NEXT", "ALS NÄCHSTES")
    fun repsOnly(r: Int) = t("$r REPS", "$r WDH")
    val restHint get() = t("OK SKIP   * OPTIONS", "OK WEITER   * OPTIONEN")

    // Menus
    val workout get() = t("WORKOUT", "TRAINING")
    val howToDoIt get() = t("HOW TO DO IT", "ANLEITUNG")
    val undoLastSet get() = t("UNDO LAST SET", "LETZTEN SATZ LÖSCHEN")
    val nextExercise get() = t("NEXT EXERCISE", "NÄCHSTE ÜBUNG")
    val machineBusy get() = t("MACHINE BUSY", "GERÄT BELEGT")
    val supersetWithNext get() = t("SUPERSET WITH NEXT", "SUPERSATZ MIT NÄCHSTER")
    val unlinkSuperset get() = t("UNLINK SUPERSET", "SUPERSATZ LÖSEN")
    val addExercise get() = t("ADD EXERCISE", "ÜBUNG HINZUFÜGEN")
    val swapExercise get() = t("SWAP EXERCISE", "ÜBUNG TAUSCHEN")
    val extraSet get() = t("EXTRA SET", "EXTRA SATZ")
    val exerciseSetup get() = t("EXERCISE SETUP", "ÜBUNG EINSTELLEN")
    val finishWorkout get() = t("FINISH WORKOUT", "TRAINING BEENDEN")
    val restOptions get() = t("REST OPTIONS", "PAUSE")
    val lessRest get() = t("15 S LESS REST", "15 S KÜRZER")
    val moreRest get() = t("15 S MORE REST", "15 S LÄNGER")

    // Toasts and reactions
    val movedToEnd get() = t("MOVED TO END", "ANS ENDE VERSCHOBEN")
    val nothingToSwap get() = t("NOTHING TO SWAP WITH", "KEINE ANDERE ÜBUNG")
    val supersetOff get() = t("SUPERSET OFF", "SUPERSATZ AUS")
    val addFirst get() = t("ADD AN EXERCISE FIRST", "ERST ÜBUNG HINZUFÜGEN")
    fun supersetWith(name: String) = t("SUPERSET: $name", "SUPERSATZ: $name")
    val undone get() = t("UNDONE", "RÜCKGÄNGIG")
    fun newPr(name: String, kg: String) = t("NEW PR: $name ${kg}KG", "REKORD: $name ${kg}KG")
    val backupRestored get() = t("BACKUP RESTORED", "BACKUP GELADEN")
    val notBackup get() = t("NOT A BLOBFIT BACKUP", "KEIN BLOBFIT BACKUP")
    val routinesLoaded get() = t("ROUTINES LOADED", "PLÄNE GELADEN")
    val hello get() = t("HELLO!", "HALLO!")
    val prBubble get() = t("PR!!", "REKORD!")
    val doneBubble get() = t("DONE!", "GESCHAFFT!")
    val reactions get() = if (de) listOf("*SCHNAUF*", "NOCH EINER!", "SUPER!", "*PUH*", "STARK!", "JAWOLL!", "*SCHWITZ*")
        else listOf("*HUFF*", "ONE MORE!", "NICE!", "*PUFF*", "STRONG!", "YEAH!", "*SWEAT*")

    // Picker and how-to
    val tabs get() = listOf(t("RECENT", "ZULETZT"), "PUSH", "PULL", t("LEGS", "BEINE"), "CORE")
    val search get() = t("SEARCH", "SUCHE")
    val newExercise get() = t("+ NEW EXERCISE", "+ NEUE ÜBUNG")
    val newExerciseTitle get() = t("NEW EXERCISE", "NEUE ÜBUNG")
    val pickerHint get() = t("2-9 SEARCH   # HOW TO", "2-9 SUCHE   # ANLEITUNG")
    val pickerSearchHint get() = t("* CLEAR   # HOW TO", "* LÖSCHEN   # ANLEITUNG")
    val works get() = t("WORKS", "TRAINIERT")
    val backToSet get() = t("BACK TO SET", "ZURÜCK ZUM SATZ")

    fun group(g: Group) = when (g) { Group.PUSH -> "PUSH"; Group.PULL -> "PULL"; Group.LEGS -> t("LEGS", "BEINE"); Group.CORE -> "CORE" }
    fun equip(e: Equip) = when (e) {
        Equip.BARBELL -> t("BARBELL", "LANGHANTEL"); Equip.DUMBBELL -> t("DUMBBELL", "KURZHANTEL")
        Equip.KETTLEBELL -> "KETTLEBELL"; Equip.MACHINE -> t("MACHINE", "MASCHINE")
        Equip.CABLE -> t("CABLE", "KABELZUG"); Equip.BODYWEIGHT -> t("BODYWEIGHT", "KÖRPERGEWICHT")
    }
    fun muscle(m: Muscle) = when (m) {
        Muscle.CHEST -> t("CHEST", "BRUST"); Muscle.SHOULDERS -> t("SHOULDERS", "SCHULTERN")
        Muscle.TRICEPS -> t("TRICEPS", "TRIZEPS"); Muscle.BICEPS -> t("BICEPS", "BIZEPS")
        Muscle.FOREARMS -> t("FOREARMS", "UNTERARME"); Muscle.BACK -> t("BACK", "RÜCKEN")
        Muscle.LOWER_BACK -> t("LOWER BACK", "UNTERER RÜCKEN"); Muscle.ABS -> t("ABS", "BAUCH")
        Muscle.GLUTES -> t("GLUTES", "PO"); Muscle.QUADS -> t("QUADS", "OBERSCHENKEL")
        Muscle.HAMSTRINGS -> t("HAMSTRINGS", "BEINBEUGER"); Muscle.ADDUCTORS -> t("INNER THIGH", "ADDUKTOREN"); Muscle.CALVES -> t("CALVES", "WADEN")
        Muscle.HEART -> t("HEART AND LUNGS", "HERZ UND LUNGE")
    }

    // Exercise setup
    val goalReps get() = t("GOAL REPS", "ZIEL WDH")
    val rangeMin get() = t("RANGE MIN", "BEREICH MIN")
    val rangeMax get() = t("RANGE MAX", "BEREICH MAX")
    fun rangeHelp(max: Int) = t("REPS RISE FIRST. AT $max REPS ON ALL SETS THE WEIGHT GOES UP.",
        "ERST STEIGEN DIE WDH. BEI $max WDH IN ALLEN SÄTZEN STEIGT DAS GEWICHT.")
    fun goalHelp(inc: String) = t("HIT THE GOAL ON ALL SETS AND THE WEIGHT GOES UP +$inc KG.",
        "ZIEL IN ALLEN SÄTZEN GESCHAFFT? DANN GIBT ES +$inc KG.")

    // Summary
    val summary1 get() = t("WORKOUT", "TRAINING")
    val summary2 get() = t("DONE!", "GESCHAFFT!")
    fun sets(n: Int) = if (de) (if (n == 1) "1 SATZ" else "$n SÄTZE") else (if (n == 1) "1 SET" else "$n SETS")
    fun newPrs(n: Int) = if (de) (if (n == 1) "1 NEUER REKORD!" else "$n NEUE REKORDE!") else (if (n == 1) "1 NEW PR!" else "$n NEW PRS!")
    val seeYou get() = t("SEE YOU NEXT TIME", "BIS ZUM NÄCHSTEN MAL")

    // Stats
    val statTabs get() = listOf(t("STATS", "STATISTIK"), t("EXERCISES", "ÜBUNGEN"), t("TROPHIES", "TROPHÄEN"), "BLOBDEX")

    // Growth
    fun stage(s: Stage) = when (s) {
        Stage.EGG -> t("EGG", "EI"); Stage.BABY -> "BABY"; Stage.KID -> t("KID", "KIND")
        Stage.TEEN -> "TEEN"; Stage.ADULT -> t("ADULT", "ERWACHSEN")
    }
    fun form(f: Form) = when (f) {
        Form.BALANCED -> t("BALANCED", "AUSGEGLICHEN"); Form.PUSH -> "PUSH"; Form.PULL -> "PULL"
        Form.LEGS -> t("LEGS", "BEINE"); Form.CARDIO -> "CARDIO"; Form.GOLDEN -> t("GOLDEN", "GOLDEN")
        Form.NIGHT_OWL -> t("NIGHT OWL", "NACHTEULE"); Form.EARLY_BIRD -> t("EARLY BIRD", "FRÜHAUFSTEHER")
        Form.ELDER -> t("ELDER", "WEISER")
    }
    fun formHint(f: Form) = when (f) {
        Form.GOLDEN -> t("TRAIN PUSH, PULL AND LEGS IN 20 WEEKS.", "PUSH, PULL UND BEINE IN 20 WOCHEN.")
        Form.NIGHT_OWL -> t("25 WORKOUTS AFTER 20:00.", "25 TRAININGS NACH 20:00.")
        Form.EARLY_BIRD -> t("25 WORKOUTS BEFORE 08:00.", "25 TRAININGS VOR 08:00.")
        Form.ELDER -> t("HIT YOUR GOAL IN 52 WEEKS.", "52 WOCHEN MIT ERREICHTEM ZIEL.")
        else -> t("TRAIN AND SEE.", "TRAINIER UND SIEH.")
    }
    fun wish(g: Group) = when (g) {
        Group.LEGS -> t("LEGS TODAY?", "HEUTE BEINE?"); Group.PUSH -> t("SOME PUSH?", "BISSCHEN PUSH?")
        Group.PULL -> t("PULL DAY?", "PULL-TAG?"); Group.CORE -> t("CORE?", "CORE?")
    }
    fun trophyLabel(tier: Tier) = t("${tier(tier)} TROPHY", "${tier(tier)}-TROPHÄE")
    val doneStamp get() = t("DONE!", "FERTIG!")
    val hey get() = t("HEY!", "HEY!")
    val restWish get() = t("GOAL MET. REST!", "ZIEL ERREICHT. PAUSE!")
    val napBubble get() = t("NAP ${Font.HEART}", "NICKERCHEN ${Font.HEART}")
    val dexNow get() = t("NOW", "JETZT")
    val dexSecrets get() = t("SECRET FORMS", "GEHEIME FORMEN")
    val aboutMore get() = t("${Font.DOWN} HOW I GROW", "${Font.DOWN} SO WACHSE ICH")
    val growTitle get() = t("HOW I GROW", "SO WACHSE ICH")
    val growRules get() = t(
        "BABY AT THE FIRST SET. KID AT 4 WORKOUTS, TEEN AT 12, ADULT AT 30. MY FORM COMES FROM WHAT YOU TRAINED IN THE LAST 8 WEEKS. AS AN ADULT I CHANGE ONLY IF A NEW PATTERN HOLDS 4 WEEKS. I NEVER GET SICK OR SHRINK BACK.",
        "BABY BEIM ERSTEN SATZ. KIND BEI 4 TRAININGS, TEEN BEI 12, ERWACHSEN BEI 30. MEINE FORM KOMMT VON DEINEM TRAINING DER LETZTEN 8 WOCHEN. ERWACHSEN ÄNDERE ICH MICH NUR, WENN EIN NEUES MUSTER 4 WOCHEN HÄLT. ICH WERDE NIE KRANK.")
    val levelWord get() = "LEVEL"
    fun xpToGo(n: Int) = t("$n XP TO GO", "NOCH $n XP")
    val weeklyStreak get() = t("WEEKLY STREAK", "WOCHENSERIE")
    fun best(n: Int) = t("BEST $n", "BESTE $n")
    val workouts get() = t("WORKOUTS", "TRAININGS")
    val last12 get() = t("LAST 12 WEEKS", "LETZTE 12 WOCHEN")
    val statsHint get() = t("${Font.LEFT}${Font.RIGHT} EXERCISES, TROPHIES", "${Font.LEFT}${Font.RIGHT} ÜBUNGEN, TROPHÄEN")
    val noSets get() = t("NO SETS YET", "NOCH KEINE SÄTZE")
    val last get() = t("LAST", "ZULETZT")
    val bestWord get() = t("BEST", "BESTWERT")
    val moreData get() = t("MORE DATA SOON", "BALD MEHR DATEN")
    val secret get() = t("SECRET", "GEHEIM")
    val keepTraining get() = t("KEEP TRAINING AND FIND OUT.", "TRAINIER WEITER UND FINDE ES HERAUS.")
    fun tier(tr: Tier) = when (tr) { Tier.BRONZE -> "BRONZE"; Tier.SILVER -> t("SILVER", "SILBER"); Tier.GOLD -> "GOLD"; Tier.PLATINUM -> t("PLATINUM", "PLATIN") }

    // Onboarding
    val nameYourBlob get() = t("NAME YOUR BLOB", "DEIN BLOB HEISST")
    val blobName get() = t("BLOB NAME", "BLOB-NAME")
    val nameHint get() = t("TYPE A NAME OR PRESS OK TO KEEP THIS ONE.", "TIPPE EINEN NAMEN ODER BEHALTE DIESEN MIT OK.")
    val textHint get() = t("BACK DELETE   0 SPACE", "ZURÜCK LÖSCHT   0 LEER")
    val weeklyGoal get() = t("WEEKLY GOAL", "WOCHENZIEL")
    val workoutsAWeek get() = t("WORKOUTS A WEEK", "TRAININGS PRO WOCHE")
    val noDaily get() = t("NO DAILY STREAKS. REST DAYS COUNT.", "KEIN TAGESZWANG. PAUSENTAGE ZÄHLEN MIT.")
    val starterPlan get() = t("STARTER PLAN", "STARTPLAN")
    val loadTemplate get() = t("LOAD TEMPLATE", "VORLAGE LADEN")
    fun template(tp: Template) = when (tp) {
        Template.PPL -> "PUSH/PULL/LEGS"; Template.FULL_BODY -> t("FULL BODY 3X", "GANZKÖRPER 3X"); Template.FREE -> t("I'LL GO FREE", "ICH TRAINIERE FREI")
    }
    fun templateDesc(tp: Template) = when (tp) {
        Template.PPL -> t("PUSH, PULL, LEGS IN ROTATION. BEST WITH 6 WORKOUTS A WEEK.", "PUSH, PULL, BEINE IM WECHSEL. AM BESTEN MIT 6 TRAININGS PRO WOCHE.")
        Template.FULL_BODY -> t("THREE FULL BODY DAYS, A B C. EVERY MUSCLE 3X A WEEK. BEST TO START.", "DREI GANZKÖRPER-TAGE, A B C. JEDER MUSKEL 3X PRO WOCHE. IDEAL ZUM START.")
        Template.FREE -> t("NO ROUTINES. PICK AS YOU GO.", "KEINE PLÄNE. WÄHLE UNTERWEGS.")
    }
    val replacesRoutines get() = t("REPLACES YOUR ROUTINES", "ERSETZT DEINE PLÄNE")
    val language get() = t("LANGUAGE", "SPRACHE")

    // Settings
    val settings get() = t("SETTINGS", "EINSTELLUNGEN")
    val routines get() = t("ROUTINES", "PLÄNE")
    val sound get() = t("SOUND", "TON")
    val keyHints get() = t("KEY HINTS", "TASTENHILFE")
    val exportData get() = t("EXPORT DATA", "DATEN EXPORTIEREN")
    val restoreBackup get() = t("RESTORE BACKUP", "BACKUP LADEN")
    val about get() = t("ABOUT", "ÜBER")
    val aboutText get() = t("NO INTERNET. NO ACCOUNTS. YOUR DATA STAYS ON THIS PHONE.",
        "KEIN INTERNET. KEIN KONTO. DEINE DATEN BLEIBEN AUF DIESEM HANDY.")

    // Routines
    val newRoutine get() = t("+ NEW ROUTINE", "+ NEUER PLAN")
    val newRoutineTitle get() = t("NEW ROUTINE", "NEUER PLAN")
    val goldNext get() = t("GOLD = NEXT UP", "GOLD = ALS NÄCHSTES")
    val addExerciseRow get() = t("+ ADD EXERCISE", "+ ÜBUNG HINZUFÜGEN")
    val routineHint get() = t("OK SWAP  ${Font.LEFT}${Font.RIGHT} SETS  * MORE", "OK TAUSCHEN  ${Font.LEFT}${Font.RIGHT} SÄTZE  * MEHR")
    val removeExercise get() = t("REMOVE EXERCISE", "ÜBUNG ENTFERNEN")
    val moveUp get() = t("MOVE UP", "NACH OBEN")
    val moveDown get() = t("MOVE DOWN", "NACH UNTEN")
    val deleteRoutine get() = t("DELETE ROUTINE", "PLAN LÖSCHEN")
    val pressToDelete get() = t("PRESS # TO DELETE", "# DRÜCKEN ZUM LÖSCHEN")
    fun routineName(id: String, en: String) = if (!de) en else when (id) {
        "legs" -> "Beine"; "fb_a" -> "Ganzkörper A"; "fb_b" -> "Ganzkörper B"; "fb_c" -> "Ganzkörper C"; else -> en
    }
}

private val trophyDe = mapOf(
    "hatched" to ("Hallo Welt" to "Brüte dein Ei aus."),
    "first_workout" to ("Erster Schweiß" to "Beende dein erstes Training."),
    "ten_workouts" to ("Stammgast" to "Beende 10 Trainings."),
    "fifty_workouts" to ("Inventar" to "Beende 50 Trainings."),
    "goal_week" to ("Woche gewonnen" to "Schaffe einmal dein Wochenziel."),
    "streak4" to ("Vier am Stück" to "Schaffe dein Wochenziel 4 Wochen in Folge."),
    "streak12" to ("Unaufhaltsam" to "Schaffe dein Wochenziel 12 Wochen in Folge."),
    "first_pr" to ("Neue Bestmarke" to "Stelle deinen ersten Rekord auf."),
    "pr25" to ("Rekordjäger" to "Stelle 25 Rekorde auf."),
    "tonne" to ("Eine Tonne" to "Bewege 1000 kg in einem Training."),
    "hundred_t" to ("Bergversetzer" to "Bewege insgesamt 100 t."),
    "balanced" to ("Ausgewogene Woche" to "Trainiere Push, Pull und Beine in einer Woche."),
    "chicken_legs" to ("Keine Hühnerbeine mehr" to "Lass die Beine deines Blobs zu Stampfern wachsen."),
    "early_bird" to ("Frühaufsteher" to "Logge einen Satz vor 7 Uhr."),
    "night_owl" to ("Nachteule" to "Logge einen Satz nach 22 Uhr."),
    "combo" to ("Kombi-Meister" to "Mache 3 Supersätze in einem Training."),
)

fun Trophy.title(): String = (if (L.de) trophyDe[id]?.first else null) ?: name
fun Trophy.howText(): String = (if (L.de) trophyDe[id]?.second else null) ?: how
fun trophyHasGerman(id: String) = id in trophyDe
