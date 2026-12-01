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
    val machineWord get() = t("MACHINE", "MASCHINE")
    val freeWord get() = t("FREE", "FREI")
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
    val minimalMode get() = t("MINIMAL MODE", "MINIMAL-MODUS")
    val style get() = t("STYLE", "STIL")
    val playful get() = t("PLAYFUL", "VERSPIELT")
    val minimal get() = t("MINIMAL", "MINIMAL")
    val playfulDesc get() = t("Hearts, stars, wishes, trophy toasts and big celebrations.", "Herzen, Sterne, Wünsche, Trophäen-Popups und große Feiern.")
    val minimalDesc get() = t("Just logging, the rest timer and a growing blob. Trophies unlock quietly in stats.", "Nur Loggen, Pausentimer und ein wachsender Blob. Trophäen landen leise in der Statistik.")
    val changeLater get() = t("Change it later in settings.", "Später in den Einstellungen änderbar.")
    val exportData get() = t("EXPORT DATA", "DATEN EXPORTIEREN")
    val restoreBackup get() = t("RESTORE BACKUP", "BACKUP LADEN")
    val about get() = t("ABOUT", "ÜBER")
    val license get() = t("CODE GPL-3.0, ART AND SOUND (C) LEUCHTTURM", "CODE GPL-3.0, GRAFIK UND TON (C) LEUCHTTURM")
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
    "first_sweat" to Triple("Erster Schweiß", "Beende dein erstes Training.", ""),
    "week_won" to Triple("Woche gewonnen", "Schaffe einmal dein Wochenziel.", ""),
    "regular" to Triple("Stammgast", "Beende 10 Trainings.", ""),
    "four_in_a_row" to Triple("Vier am Stück", "Schaffe dein Wochenziel 4 Wochen in Folge.", ""),
    "weekend_warrior" to Triple("Wochenendkrieger", "Trainiere an einem Samstag und dem Sonntag danach.", ""),
    "gym_furniture" to Triple("Inventar", "Beende 50 Trainings.", ""),
    "unstoppable" to Triple("Unaufhaltsam", "Schaffe dein Wochenziel 12 Wochen in Folge.", ""),
    "new_best" to Triple("Neue Bestmarke", "Stelle deinen ersten Rekord auf.", ""),
    "pr_parade" to Triple("Rekordparade", "Stelle 3 Rekorde in einem Training auf.", ""),
    "one_tonne" to Triple("Eine Tonne", "Bewege 1.000 kg in einem Training.", ""),
    "triple_digits" to Triple("Dreistellig", "Hebe 100 kg in einem Satz.", ""),
    "double_up" to Triple("Verdoppelt", "Verdopple dein erstes Gewicht bei einer Übung.", ""),
    "pr_hunter" to Triple("Rekordjäger", "Stelle 25 Rekorde auf.", ""),
    "mountain_mover" to Triple("Bergversetzer", "Bewege insgesamt 250 t.", ""),
    "explorer" to Triple("Entdecker", "Probiere 10 verschiedene Übungen.", ""),
    "leg_day_survivor" to Triple("Beintag überlebt", "Beende dein erstes Beintraining.", ""),
    "own_recipe" to Triple("Eigenes Rezept", "Bau deinen eigenen Plan.", ""),
    "balanced_week" to Triple("Ausgewogene Woche", "Trainiere Push, Pull und Beine in einer Woche.", ""),
    "big_guns" to Triple("Dicke Arme", "Lass die Arme deines Blobs stark werden.", ""),
    "wingspan" to Triple("Spannweite", "Lass den Rücken deines Blobs zum V werden.", ""),
    "no_more_chicken" to Triple("Keine Hühnerbeine", "Lass die Beine deines Blobs zu Stampfern wachsen.", ""),
    "peak_blob" to Triple("Gipfel-Blob", "Bring Arme, Rücken und Beine aufs Maximum.", ""),
    "early_bird" to Triple("Frühaufsteher", "Logge einen Satz vor 07:00.", "Der frühe Blob fängt die Gains."),
    "night_owl" to Triple("Nachteule", "Logge einen Satz nach 22:00.", "Wer stemmt um diese Zeit?"),
    "midnight_snack" to Triple("Mitternachtssnack", "Logge einen Satz um genau 00:00.", "Timing ist alles."),
    "jingle_lifts" to Triple("Jingle Lifts", "Trainiere zwischen 24. und 26. Dezember.", "Ho ho ho."),
    "the_answer" to Triple("Die Antwort", "Mache genau 42 Wdh. in einem Training.", "Das Leben, das Universum und Wdh."),
    "elite" to Triple("Elite", "Bewege genau 1.337 kg in einem Training.", "Gamer wissen Bescheid."),
    "just_one_rep" to Triple("Nur eine Wdh.", "Logge einen Satz mit genau 1 Wdh.", "Manchmal reicht einmal."),
    "air_lifter" to Triple("Luftstemmer", "Logge einen Satz mit 0 kg.", "Leichter als es aussieht."),
    "groundhog_day" to Triple("Murmeltiertag", "Mache 10 Sätze einer Übung in einem Training.", "Hatten wir das nicht schon?"),
    "all_you_can_lift" to Triple("All you can lift", "Mache 8 verschiedene Übungen in einem Training.", "Einmal alles, bitte."),
    "minimalist" to Triple("Minimalist", "Beende ein Training mit nur 1 Satz.", "Zählt trotzdem!"),
    "pyramid_scheme" to Triple("Pyramidensystem", "Steigere das Gewicht 5 Sätze in Folge.", "Hoch, hoch, hoch, hoch, hoch."),
    "coffee_break" to Triple("Kaffeepause", "Pausiere 10+ Minuten zwischen zwei Sätzen.", "Lass dir Zeit."),
    "hello_world" to Triple("Hallo Welt", "Brüte dein Ei aus.", "Da wackelt etwas..."),
    "name_tag" to Triple("Namensschild", "Gib deinem Blob einen Namen.", ""),
    "boop" to Triple("Boop", "Stups deinen Blob 10 Mal an.", "Sieht weich aus."),
    "rise_and_shine" to Triple("Aufgewacht", "Weck deinen müden Blob mit einem Training.", "Psst, jemand macht ein Nickerchen."),
    "welcome_back" to Triple("Willkommen zurück", "Trainiere wieder nach 3+ Wochen Pause.", "Dein Blob hat dich vermisst. Nett."),
    "cheat_code" to Triple("Cheat-Code", "Tippe 2562 (B-L-O-B) auf dem Startbildschirm.", "Versuch mal, etwas zu buchstabieren."),
    "fine_print" to Triple("Kleingedrucktes", "Lies den Info-Bildschirm bis zum Ende.", "Niemand liest den Abspann."),
    "oops" to Triple("Hoppla", "Mache 10 Sätze rückgängig.", "Passiert jedem."),
    "thumb_day" to Triple("Daumentag", "Drücke 1.000 Tasten in der App.", "Deine Daumen trainieren mit."),
    "rest_respecter" to Triple("Pausenprofi", "Lass den Pausen-Timer 50 Mal ablaufen.", ""),
    "trophy_shelf" to Triple("Trophäenregal", "Schalte 10 Trophäen frei.", ""),
    "triple_toast" to Triple("Dreifacher Toast", "Schalte 3 Trophäen in einem Training frei.", "Toast, Toast, Toast."),
    "half_shelf" to Triple("Halbes Regal", "Schalte die Hälfte aller Trophäen frei.", ""),
    "blob_legend" to Triple("Blob-Legende", "Schalte alle anderen Trophäen frei.", ""),
)

fun Trophy.title(): String = (if (L.de) trophyDe[id]?.first else null) ?: name
fun Trophy.howText(): String = (if (L.de) trophyDe[id]?.second else null) ?: how
fun Trophy.teaserText(): String = (if (L.de) trophyDe[id]?.third?.takeIf { it.isNotEmpty() } else null) ?: teaser.ifEmpty { L.keepTraining }
fun trophyHasGerman(id: String) = id in trophyDe
