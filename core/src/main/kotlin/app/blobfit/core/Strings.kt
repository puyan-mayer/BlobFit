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
    val on get() = t("ON", "AN")
    val off get() = t("OFF", "AUS")
    val save get() = t("SAVE", "SPEICHERN")
    val next get() = t("NEXT", "WEITER")
    val start get() = t("START", "LOS")
    val pick get() = t("PICK", "WÄHLEN")
    val kg get() = "KG"
    /** Shown instead of a weight for bodyweight sets. */
    val bodyweightShort get() = t("BW", "KÖRPER")
    val reps get() = t("REPS", "WDH")
    val min get() = "MIN"
    val sec get() = t("SEC", "SEK")
    /** Stepper label for the help kg on assisted machines. */
    val assistKg get() = t("HELP KG", "HILFE KG")
    val stepKg get() = t("STEP KG", "SCHRITT KG")
    val assistHelp get() = t("LESS HELP KG = STRONGER. AT THE TOP OF THE RANGE THE HELP GOES DOWN.",
        "WENIGER HILFE KG = STÄRKER. AM ENDE DES BEREICHS SINKT DIE HILFE.")
    val lv get() = "LV"
    val levelWord get() = "LEVEL"
    fun level(n: Int) = "LEVEL $n!"

    // Home
    val hatchMe get() = t("LOG A SET TO HATCH ME", "EIN SATZ, DANN SCHLÜPFE ICH")
    val continueWorkout get() = t("CONTINUE WORKOUT", "TRAINING FORTSETZEN")
    val startFree get() = t("START FREE WORKOUT", "FREIES TRAINING")
    fun startRoutine(name: String) = t("START $name", "$name STARTEN")
    fun weekLine(done: Int, goal: Int) = t("$done OF $goal THIS WEEK", "$done VON $goal DIESE WOCHE")
    val freeShort get() = t("FREE", "FREI")

    // Set screen
    fun set(n: Int) = t("SET $n", "SATZ $n")
    fun setShort(n: Int, m: Int) = t("SET $n/$m", "SATZ $n/$m")
    fun setOf(n: Int, m: Int) = t("SET $n OF $m", "SATZ $n VON $m")
    fun lastTime(v: String) = t("LAST TIME $v", "LETZTES MAL $v")
    fun prevSet(n: Int, v: String) = t("SET $n: $v", "SATZ $n: $v")
    val setTeach get() = t("${Font.LEFT}${Font.RIGHT} SWITCH  0-9 TYPE", "${Font.LEFT}${Font.RIGHT} WECHSELN  0-9 TIPPEN")
    val superset get() = t("SUPERSET", "SUPERSATZ")
    val newHowTo get() = t("NEW? * HOW TO", "NEU? * ANLEITUNG")
    // Soft key bar labels.
    val skMenu get() = t("MENU", "MENÜ")
    val skStats get() = "STATS"
    val skLog get() = t("LOG SET", "EINTRAGEN")
    val skSkip get() = t("SKIP", "WEITER")
    val skUndo get() = t("UNDO", "ZURÜCK")
    val skBack get() = t("BACK", "ZURÜCK")
    val skClose get() = t("CLOSE", "SCHLIESSEN")
    val skDelete get() = t("DELETE", "LÖSCHEN")
    val skClear get() = t("CLEAR", "LEEREN")
    val freeWorkout get() = t("FREE WORKOUT", "FREIES TRAINING")
    val pickExercise get() = t("PICK AN EXERCISE", "ÜBUNG WÄHLEN")

    // Rest
    val rest get() = t("REST", "PAUSE")
    val nextUp get() = t("NEXT", "ALS NÄCHSTES")
    fun repsOnly(r: Int) = t("$r REPS", "$r WDH")

    // Menus
    val workout get() = t("WORKOUT", "TRAINING")
    val howToDoIt get() = t("HOW TO DO IT", "ANLEITUNG")
    val undoLastSet get() = t("UNDO LAST SET", "SATZ RÜCKGÄNGIG")
    val doItLater get() = t("DO IT LATER", "SPÄTER MACHEN")
    val thisExercise get() = t("THIS EXERCISE...", "DIESE ÜBUNG...")
    val supersetWithNext get() = t("SUPERSET WITH NEXT", "SUPERSATZ MIT NÄCHSTER")
    val unlinkSuperset get() = t("UNLINK SUPERSET", "SUPERSATZ LÖSEN")
    val addExercise get() = t("ADD EXERCISE", "ÜBUNG HINZUFÜGEN")
    val swapExercise get() = t("SWAP EXERCISE", "ÜBUNG TAUSCHEN")
    val extraSet get() = t("EXTRA SET", "EXTRASATZ")
    val exerciseSetup get() = t("EXERCISE SETUP", "ÜBUNG EINRICHTEN")
    val finishWorkout get() = t("FINISH WORKOUT", "TRAINING BEENDEN")

    // Toasts and reactions
    val movedToEnd get() = t("MOVED TO END", "ANS ENDE VERSCHOBEN")
    val nothingToSwap get() = t("NOTHING TO SWAP WITH", "KEINE ANDERE ÜBUNG")
    val supersetOff get() = t("SUPERSET OFF", "SUPERSATZ AUS")
    val addFirst get() = t("ADD AN EXERCISE FIRST", "ERST ÜBUNG HINZUFÜGEN")
    fun supersetWith(name: String) = t("SUPERSET: $name", "SUPERSATZ: $name")
    val undone get() = t("UNDONE", "RÜCKGÄNGIG")
    fun newPr(name: String, kg: String) = t("NEW PR: $name $kg KG", "REKORD: $name $kg KG")
    val backupRestored get() = t("BACKUP RESTORED", "BACKUP GELADEN")
    val notBackup get() = t("NOT A BLOBFIT BACKUP", "KEIN BLOBFIT-BACKUP")
    val backupTooNew get() = t("NEWER BACKUP. UPDATE BLOBFIT FIRST.", "NEUERES BACKUP. ERST APP AKTUALISIEREN.")
    val routinesLoaded get() = t("TEMPLATE LOADED", "VORLAGE GELADEN")
    val hello get() = t("HELLO!", "HALLO!")

    // Picker and how-to
    val tabs get() = listOf(t("RECENT", "ZULETZT")) + Group.entries.map { group(it) }
    val search get() = t("SEARCH", "SUCHE")
    val newExercise get() = t("+ NEW EXERCISE", "+ NEUE ÜBUNG")
    val newExerciseTitle get() = t("NEW EXERCISE", "NEUE ÜBUNG")
    val groupWord get() = t("GROUP", "GRUPPE")
    val equipWord get() = t("EQUIPMENT", "AUSRÜSTUNG")
    val pickerHint get() = t("2-9 SEARCH   # HOW TO", "2-9 SUCHE   # ANLEITUNG")
    val works get() = t("WORKS", "TRAINIERT")
    val backToSet get() = t("BACK TO SET", "ZUM SATZ")

    /** Muscle groups: gym words in English, all four translated in German. */
    fun group(g: Group) = when (g) {
        Group.PUSH -> t("PUSH", "DRÜCKEN"); Group.PULL -> t("PULL", "ZIEHEN"); Group.LEGS -> t("LEGS", "BEINE"); Group.CORE -> t("CORE", "RUMPF")
    }
    fun equip(e: Equip) = when (e) {
        Equip.BARBELL -> t("BARBELL", "LANGHANTEL"); Equip.DUMBBELL -> t("DUMBBELL", "KURZHANTEL")
        Equip.KETTLEBELL -> "KETTLEBELL"; Equip.MACHINE -> t("MACHINE", "GERÄT")
        Equip.CABLE -> t("CABLE", "KABELZUG"); Equip.BODYWEIGHT -> t("BODYWEIGHT", "KÖRPERGEWICHT")
    }
    fun muscle(m: Muscle) = when (m) {
        Muscle.CHEST -> t("CHEST", "BRUST"); Muscle.SHOULDERS -> t("SHOULDERS", "SCHULTERN")
        Muscle.TRICEPS -> t("TRICEPS", "TRIZEPS"); Muscle.BICEPS -> t("BICEPS", "BIZEPS")
        Muscle.FOREARMS -> t("FOREARMS", "UNTERARME"); Muscle.BACK -> t("BACK", "RÜCKEN")
        Muscle.LOWER_BACK -> t("LOWER BACK", "UNTERER RÜCKEN"); Muscle.ABS -> t("ABS", "BAUCH")
        Muscle.GLUTES -> t("GLUTES", "GESÄSS"); Muscle.QUADS -> t("QUADS", "BEINSTRECKER")
        Muscle.HAMSTRINGS -> t("HAMSTRINGS", "BEINBEUGER"); Muscle.ADDUCTORS -> t("INNER THIGH", "INNENSCHENKEL"); Muscle.CALVES -> t("CALVES", "WADEN")
        Muscle.HEART -> t("HEART AND LUNGS", "HERZ UND LUNGE")
    }

    // Exercise setup
    val goalReps get() = t("GOAL REPS", "ZIEL WDH")
    val rangeMin get() = t("RANGE MIN", "BEREICH MIN")
    val rangeMax get() = t("RANGE MAX", "BEREICH MAX")
    fun rangeHelp(max: Int) = t("REPS RISE FIRST. AT $max REPS ON ALL SETS THE WEIGHT GOES UP.",
        "ERST STEIGEN DIE WIEDERHOLUNGEN. SCHAFFST DU $max IN ALLEN SÄTZEN, STEIGT DAS GEWICHT.")
    fun goalHelp(inc: String) = t("HIT THE GOAL ON ALL SETS AND THE WEIGHT GOES UP +$inc KG.",
        "SCHAFFST DU DAS ZIEL IN ALLEN SÄTZEN, GIBT ES +$inc KG.")

    // Summary
    fun sets(n: Int) = if (de) (if (n == 1) "1 SATZ" else "$n SÄTZE") else (if (n == 1) "1 SET" else "$n SETS")
    val newPrBig get() = t("NEW PR!", "REKORD!")
    val newPrCard get() = t("NEW PR", "NEUER REKORD")
    fun moreKg(kg: String) = t("+$kg KG ON YOUR BEST", "+$kg KG ÜBER DEINEM BESTWERT")
    fun lessHelp(kg: String) = t("$kg KG LESS HELP", "$kg KG WENIGER HILFE")
    fun moreReps(n: Int) = if (de) (if (n == 1) "+1 WDH ÜBER DEINEM BESTWERT" else "+$n WDH ÜBER DEINEM BESTWERT") else (if (n == 1) "+1 REP ON YOUR BEST" else "+$n REPS ON YOUR BEST")
    fun morePrs(n: Int) = t("+$n MORE", "+$n WEITERE")
    fun xpPlus(n: Int) = "+$n XP"
    val weekGoalHit get() = t("WEEK GOAL HIT!", "WOCHENZIEL!")
    fun minutes(n: Int) = "$n MIN"
    val minimalTip get() = t("TIP: MINIMAL MODE IN * MENU", "TIPP: MINIMAL-MODUS IM * MENÜ")
    fun newPrs(n: Int) = if (de) (if (n == 1) "1 NEUER REKORD!" else "$n NEUE REKORDE!") else (if (n == 1) "1 NEW PR!" else "$n NEW PRS!")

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
        Form.ELDER -> t("ELDER", "WEISER"); Form.UNKNOWN -> "?"
    }
    fun formHint(f: Form) = when (f) {
        Form.GOLDEN -> t("TRAIN PUSH, PULL AND LEGS IN 20 WEEKS.", "PUSH, PULL UND BEINE IN 20 WOCHEN.")
        Form.NIGHT_OWL -> t("${Rules.SECRET_TIMES} WORKOUTS FROM ${Rules.NIGHT_FROM}:00.", "${Rules.SECRET_TIMES} TRAININGS AB ${Rules.NIGHT_FROM} UHR.")
        Form.EARLY_BIRD -> t("${Rules.SECRET_TIMES} WORKOUTS BEFORE ${"%02d".format(Rules.MORNING_UNTIL)}:00.", "${Rules.SECRET_TIMES} TRAININGS VOR ${Rules.MORNING_UNTIL} UHR.")
        Form.ELDER -> t("HIT YOUR GOAL IN 52 WEEKS.", "52 WOCHEN MIT ERREICHTEM ZIEL.")
        else -> t("TRAIN AND FIND OUT.", "TRAINIERE UND FINDE ES HERAUS.")
    }
    fun wish(g: Group) = when (g) {
        Group.LEGS -> t("LEGS TODAY?", "HEUTE BEINE?"); Group.PUSH -> t("SOME PUSH?", "HEUTE DRÜCKEN?")
        Group.PULL -> t("PULL DAY?", "HEUTE ZIEHEN?"); Group.CORE -> t("CORE?", "HEUTE RUMPF?")
    }
    fun trophyLabel(tier: Tier) = t("${tier(tier)} TROPHY", "${tier(tier)}-TROPHÄE")
    val doneStamp get() = t("DONE!", "GESCHAFFT!")
    val hey get() = t("HEY!", "HEY!")
    val restWish get() = t("GOAL MET. REST!", "ZIEL ERREICHT. PAUSE!")
    val napBubble get() = t("NAP ${Font.HEART}", "NICKERCHEN ${Font.HEART}")
    val dexNow get() = t("NOW", "JETZT")
    val dexSecrets get() = t("SECRET FORMS", "GEHEIME FORMEN")
    val aboutMore get() = t("${Font.DOWN} HOW I GROW", "${Font.DOWN} SO WACHSE ICH")
    val growTitle get() = t("HOW I GROW", "SO WACHSE ICH")
    val safetyTitle get() = t("TRAIN SAFELY", "SICHER TRAINIEREN")
    val safetyText get() = t(
        "BLOBFIT IS A LOGBOOK, NOT MEDICAL ADVICE. WARM UP, START LIGHT AND STOP IF SOMETHING HURTS. IF YOU HAVE A HEALTH CONDITION, ASK A DOCTOR FIRST.",
        "BLOBFIT IST EIN TRAININGSBUCH, KEINE MEDIZINISCHE BERATUNG. WÄRM DICH AUF, STARTE LEICHT UND HÖR AUF, WENN ETWAS WEHTUT. MIT VORERKRANKUNG ERST ÄRZTLICH ABKLÄREN.")
    val safetyShort get() = t("NOT MEDICAL ADVICE. START LIGHT, STOP IF IT HURTS.", "KEINE MEDIZINISCHE BERATUNG. LEICHT STARTEN, BEI SCHMERZ AUFHÖREN.")
    val feedback get() = t("FEEDBACK", "FEEDBACK")
    val writeMail get() = t("WRITE", "SCHREIBEN")
    val aboutSafety get() = "${Font.DOWN} $safetyTitle"
    val growRules get() = t(
        "BABY AT THE FIRST SET. KID AT 4 WORKOUTS, TEEN AT 12, ADULT AT 30. MY FORM COMES FROM WHAT YOU TRAINED IN THE LAST 8 WEEKS. AS AN ADULT I CHANGE ONLY IF A NEW PATTERN HOLDS 4 WEEKS. I NEVER GET SICK OR SHRINK BACK.",
        "BABY BEIM ERSTEN SATZ. KIND NACH 4 TRAININGS, TEEN NACH 12, ERWACHSEN NACH 30. MEINE FORM KOMMT VON DEINEM TRAINING DER LETZTEN 8 WOCHEN. ALS ERWACHSENER ÄNDERE ICH MICH NUR, WENN EIN NEUES MUSTER 4 WOCHEN HÄLT. ICH WERDE NIE KRANK UND SCHRUMPFE NIE.")
    fun xpToGo(n: Int) = t("$n XP TO GO", "NOCH $n XP")
    val weeklyStreak get() = t("WEEKLY STREAK", "WOCHENSERIE")
    fun best(n: Int) = t("BEST $n", "BESTE $n")
    val workouts get() = t("WORKOUTS", "TRAININGS")
    val last12 get() = t("LAST 12 WEEKS", "LETZTE 12 WOCHEN")
    val statsHint get() = t("${Font.LEFT}${Font.RIGHT} EXERCISES, TROPHIES", "${Font.LEFT}${Font.RIGHT} ÜBUNGEN, TROPHÄEN")
    val noSets get() = t("NO SETS YET", "NOCH KEINE SÄTZE")
    val last get() = t("LAST", "ZULETZT")
    val bestWord get() = t("PR", "REKORD")
    val moreData get() = t("MORE DATA SOON", "BALD MEHR DATEN")
    val secret get() = t("SECRET", "GEHEIM")
    val keepTraining get() = t("KEEP TRAINING AND FIND OUT.", "TRAINIERE WEITER UND FINDE ES HERAUS.")
    /** Tier names; the only source for them (Tier itself has no label). */
    fun tier(tr: Tier) = when (tr) { Tier.BRONZE -> "BRONZE"; Tier.SILVER -> t("SILVER", "SILBER"); Tier.GOLD -> "GOLD"; Tier.PLATINUM -> t("PLATINUM", "PLATIN") }

    // Onboarding
    val nameYourBlob get() = t("NAME YOUR BLOB", "DEIN BLOB HEISST")
    val blobName get() = t("BLOB NAME", "BLOB-NAME")
    val nameHint get() = t("TYPE A NAME OR PRESS OK TO KEEP THIS ONE.", "TIPPE EINEN NAMEN ODER BEHALTE IHN MIT OK.")
    val weeklyGoal get() = t("WEEKLY GOAL", "WOCHENZIEL")
    val workoutsAWeek get() = t("WORKOUTS A WEEK", "TRAININGS PRO WOCHE")
    val noDaily get() = t("NO DAILY STREAKS. REST DAYS COUNT.", "KEINE TAGESSERIE. RUHETAGE ZÄHLEN MIT.")
    val starterPlan get() = t("PICK A TEMPLATE", "VORLAGE WÄHLEN")
    val loadTemplate get() = t("LOAD TEMPLATE", "VORLAGE LADEN")
    fun template(tp: Template) = when (tp) {
        Template.PPL -> "PUSH/PULL/LEGS"; Template.FULL_BODY -> t("FULL BODY 3X", "GANZKÖRPER 3X"); Template.CUSTOM -> t("BUILD MY OWN", "SELBST BAUEN"); Template.FREE -> t("FREE WORKOUT", "FREIES TRAINING")
    }
    fun templateDesc(tp: Template) = when (tp) {
        Template.PPL -> t("PUSH, PULL, LEGS IN ROTATION. BEST WITH 6 WORKOUTS A WEEK.", "DRÜCKEN, ZIEHEN, BEINE IM WECHSEL. AM BESTEN MIT 6 TRAININGS PRO WOCHE.")
        Template.FULL_BODY -> t("THREE FULL BODY DAYS, A B C. EVERY MUSCLE 3X A WEEK. BEST TO START.", "DREI GANZKÖRPERTAGE, A B C. JEDER MUSKEL 3X PRO WOCHE. IDEAL FÜR DEN START.")
        Template.CUSTOM -> t("START EMPTY. ADD YOUR OWN DAYS AND EXERCISES NEXT.", "LEER STARTEN. GLEICH EIGENE TAGE UND ÜBUNGEN ANLEGEN.")
        Template.FREE -> t("NO ROUTINES. PICK AS YOU GO.", "KEINE PLÄNE. DU WÄHLST IM TRAINING.")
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
    val exportData get() = t("EXPORT DATA", "DATEN EXPORTIEREN")
    val restoreBackup get() = t("RESTORE BACKUP", "BACKUP LADEN")
    val restoreBody get() = t("REPLACES ALL WORKOUTS, TROPHIES AND YOUR BLOB ON THIS PHONE WITH THE BACKUP.",
        "ERSETZT ALLE TRAININGS, TROPHÄEN UND DEINEN BLOB AUF DIESEM HANDY DURCH DAS BACKUP.")
    val pickFile get() = t("PICK FILE", "DATEI WÄHLEN")
    val exported get() = t("EXPORT SAVED", "EXPORT GESPEICHERT")
    val exportFailed get() = t("COULD NOT SAVE", "SPEICHERN FEHLGESCHLAGEN")
    val cancel get() = t("CANCEL", "ABBRECHEN")
    val replace get() = t("REPLACE", "ERSETZEN")
    fun replacesRoutinesBody(n: Int) = t("REPLACES YOUR $n ROUTINES. YOUR WORKOUT HISTORY STAYS.", "ERSETZT DEINE $n PLÄNE. DEIN TRAININGSVERLAUF BLEIBT.")
    val poundAgainClears get() = t("# AGAIN CLEARS ALL", "# NOCHMAL LÖSCHT ALLES")
    val about get() = t("ABOUT", "ÜBER")
    val license get() = t("CODE GPL-3.0, ART AND SOUND (C) PUYAN MAYER", "CODE GPL-3.0, GRAFIK UND TON (C) PUYAN MAYER")
    val aboutText get() = t("NO INTERNET. NO ACCOUNTS. YOUR DATA STAYS ON THIS PHONE.",
        "KEIN INTERNET. KEIN KONTO. DEINE DATEN BLEIBEN AUF DIESEM HANDY.")

    // Routines
    val newRoutine get() = t("+ NEW ROUTINE", "+ NEUER PLAN")
    val yourPlan get() = t("YOUR PLAN", "DEIN PLAN")
    val newDay get() = t("+ NEW DAY", "+ NEUER TAG")
    val planReady get() = t("DONE, LET'S GO", "FERTIG, LOS GEHT'S")
    val planTeach get() = t("OPEN A DAY. SWAP WHAT YOUR GYM DOES NOT HAVE.", "TAG ÖFFNEN. TAUSCHE, WAS DEIN STUDIO NICHT HAT.")
    val skEdit get() = t("EDIT", "ÄNDERN")
    val skNext get() = t("NEXT", "WEITER")
    val newRoutineTitle get() = t("NEW ROUTINE", "NEUER PLAN")
    val goldNext get() = t("GOLD = NEXT UP", "GOLD = ALS NÄCHSTES")
    val addExerciseRow get() = t("+ ADD EXERCISE", "+ ÜBUNG HINZUFÜGEN")
    val routineHint get() = t("${Font.LEFT}${Font.RIGHT} SETS   5 ADD   0 REMOVE", "${Font.LEFT}${Font.RIGHT} SÄTZE   5 NEU   0 WEG")
    val skSwap get() = t("SWAP", "TAUSCHEN")
    val removeExercise get() = t("REMOVE EXERCISE", "ÜBUNG ENTFERNEN")
    val moveUp get() = t("MOVE UP", "NACH OBEN")
    val moveDown get() = t("MOVE DOWN", "NACH UNTEN")
    val deleteRoutine get() = t("DELETE ROUTINE", "PLAN LÖSCHEN")
    val pressToDelete get() = t("PRESS # TO DELETE", "# DRÜCKEN ZUM LÖSCHEN")
    fun routineName(id: String, en: String) = if (!de) en else when (id) {
        "push" -> "Drücken"; "pull" -> "Ziehen"; "legs" -> "Beine"; "fb_a" -> "Ganzkörper A"; "fb_b" -> "Ganzkörper B"; "fb_c" -> "Ganzkörper C"; else -> en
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
    "new_best" to Triple("Erster Rekord", "Stelle deinen ersten Rekord auf.", ""),
    "pr_parade" to Triple("Rekordparade", "Stelle 3 Rekorde in einem Training auf.", ""),
    "one_tonne" to Triple("Eine Tonne", "Bewege 1000 kg in einem Training.", ""),
    "triple_digits" to Triple("Dreistellig", "Hebe 100 kg in einem Satz.", ""),
    "double_up" to Triple("Verdoppelt", "Verdopple dein erstes Gewicht bei einer Übung.", ""),
    "pr_hunter" to Triple("Rekordjäger", "Stelle 25 Rekorde auf.", ""),
    "mountain_mover" to Triple("Bergversetzer", "Bewege insgesamt 250 t.", ""),
    "explorer" to Triple("Entdecker", "Probiere 10 verschiedene Übungen.", ""),
    "leg_day_survivor" to Triple("Beintag überlebt", "Beende dein erstes Beintraining.", ""),
    "own_recipe" to Triple("Eigenes Rezept", "Bau deinen eigenen Plan.", ""),
    "balanced_week" to Triple("Runde Woche", "Trainiere Drücken, Ziehen und Beine in einer Woche.", ""),
    "big_guns" to Triple("Dicke Arme", "Lass die Arme deines Blobs stark werden.", ""),
    "wingspan" to Triple("Spannweite", "Lass den Rücken deines Blobs zum V werden.", ""),
    "no_more_chicken" to Triple("Stampfer", "Lass die Beine deines Blobs zu Stampfern wachsen.", ""),
    "peak_blob" to Triple("Gipfel-Blob", "Bring Arme, Rücken und Beine aufs Maximum.", ""),
    "early_bird" to Triple("Frühaufsteher", "Mach einen Satz vor ${Rules.MORNING_UNTIL} Uhr.", "Der frühe Blob fängt den Pump."),
    "night_owl" to Triple("Nachteule", "Mach einen Satz ab ${Rules.NIGHT_FROM} Uhr.", "Wer stemmt denn um diese Zeit?"),
    "midnight_snack" to Triple("Mitternacht", "Mach einen Satz um genau 0 Uhr.", "Timing ist alles."),
    "jingle_lifts" to Triple("Jingle Lifts", "Trainiere zwischen 24. und 26. Dezember.", "Ho ho ho."),
    "the_answer" to Triple("Die Antwort", "Mache genau 42 Wdh. in einem Training.", "Das Leben, das Universum und Wdh."),
    "elite" to Triple("Elite", "Bewege genau 1337 kg in einem Training.", "Gamer wissen Bescheid."),
    "just_one_rep" to Triple("Nur eine Wdh.", "Mach einen Satz mit genau 1 Wdh.", "Manchmal reicht einmal."),
    "air_lifter" to Triple("Luftstemmer", "Mach einen Satz mit 0 kg.", "Leichter als es aussieht."),
    "groundhog_day" to Triple("Murmeltiertag", "Mache 10 Sätze einer Übung in einem Training.", "Hatten wir das nicht schon?"),
    "all_you_can_lift" to Triple("All you can lift", "Mache 8 verschiedene Übungen in einem Training.", "Einmal alles, bitte."),
    "minimalist" to Triple("Minimalist", "Beende ein Training mit nur 1 Satz.", "Zählt trotzdem!"),
    "pyramid_scheme" to Triple("Pyramidensystem", "Steigere das Gewicht 5 Sätze in Folge.", "Hoch, hoch, hoch, hoch, hoch."),
    "coffee_break" to Triple("Kaffeepause", "Pausiere 10+ Minuten zwischen zwei Sätzen.", "Lass dir Zeit."),
    "hello_world" to Triple("Hallo Welt", "Brüte dein Ei aus.", "Da wackelt etwas..."),
    "name_tag" to Triple("Namensschild", "Gib deinem Blob einen Namen.", ""),
    "boop" to Triple("Boop", "Stups deinen Blob 10-mal an.", "Sieht weich aus."),
    "rise_and_shine" to Triple("Aufgewacht", "Weck deinen müden Blob mit einem Training.", "Psst, jemand macht ein Nickerchen."),
    "welcome_back" to Triple("Wieder da", "Trainiere wieder nach ${Rules.WELCOME_BACK_DAYS / 7} Wochen Pause.", "Dein Blob hat dich vermisst."),
    "cheat_code" to Triple("Cheat-Code", "Tippe 2562 (B-L-O-B) auf dem Startbildschirm.", "Versuch mal, etwas zu buchstabieren."),
    "fine_print" to Triple("Kleingedrucktes", "Lies den Info-Bildschirm bis zum Ende.", "Niemand liest den Abspann."),
    "oops" to Triple("Hoppla", "Mache 10 Sätze rückgängig.", "Passiert jedem."),
    "thumb_day" to Triple("Daumentag", "Drücke 1000 Tasten in der App.", "Deine Daumen trainieren mit."),
    "rest_respecter" to Triple("Pausenprofi", "Lass den Pausentimer 50-mal ablaufen.", ""),
    "trophy_shelf" to Triple("Trophäenregal", "Schalte 10 Trophäen frei.", ""),
    "triple_toast" to Triple("Dreifacher Toast", "Schalte 3 Trophäen in einem Training frei.", "Toast, Toast, Toast."),
    "half_shelf" to Triple("Halbes Regal", "Schalte die Hälfte aller Trophäen frei.", ""),
    "blob_legend" to Triple("Blob-Legende", "Schalte alle anderen Trophäen frei.", ""),
)

fun Trophy.title(): String = (if (L.de) trophyDe[id]?.first else null) ?: name
fun Trophy.howText(): String = (if (L.de) trophyDe[id]?.second else null) ?: how
fun Trophy.teaserText(): String = (if (L.de) trophyDe[id]?.third?.takeIf { it.isNotEmpty() } else null) ?: teaser.ifEmpty { L.keepTraining }
fun trophyHasGerman(id: String) = id in trophyDe
