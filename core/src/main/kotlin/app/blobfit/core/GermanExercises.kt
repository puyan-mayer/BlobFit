package app.blobfit.core

/** German exercise names and how-to cues. English names stay searchable in T9. */
object GermanExercises {
    private val names = HashMap<String, String>()
    private val cues = HashMap<String, String>()

    private fun g(id: String, name: String, cue: String) { names[id] = name; cues[id] = cue }

    fun name(id: String): String? = names[id]
    fun cue(id: String): String? = cues[id]
    fun has(id: String) = id in names && id in cues

    init {
        // Push
        g("bench", "Bankdrücken", "Flach auf die Bank, Füße am Boden. Stange zur Brust senken, hochdrücken.")
        g("incline_bench", "Schrägbankdrücken", "Bank leicht schräg. Stange zur oberen Brust senken, hochdrücken.")
        g("db_bench", "Kurzhantel-Bankdrücken", "Flach liegen, je eine Hantel. Zur Brust senken, zusammen hochdrücken.")
        g("db_incline", "Schrägbank mit Kurzhanteln", "Bank schräg. Hanteln zur Brust senken, hochdrücken.")
        g("chest_press", "Brustpresse", "Rücken anlehnen, Griffe auf Brusthöhe. Nach vorn drücken, langsam zurück.")
        g("incline_chest_press", "Schräge Brustpresse", "Anlehnen, Griffe nach vorn oben drücken, langsam zurück.")
        g("pec_deck", "Butterfly", "Aufrecht sitzen, Arme an die Polster. Vor dir zusammenführen, langsam öffnen.")
        g("cable_fly", "Kabelzug-Fliegende", "Zwischen die Züge stellen. Im Bogen nach vorn umarmen, Arme leicht gebeugt.")
        g("db_fly", "Kurzhantel-Fliegende", "Flach liegen, Arme oben. Im Bogen weit öffnen, wieder zusammen.")
        g("ohp", "Schulterdrücken stehend", "Stehen, Stange am Kinn. Gerade über den Kopf drücken, zum Kinn senken.")
        g("db_shoulder_press", "Kurzhantel-Schulterdrücken", "Aufrecht sitzen, Hanteln an den Ohren. Hochdrücken, zurück auf Ohrhöhe.")
        g("shoulder_press", "Schulterpresse", "Aufrecht sitzen, Griffe an den Schultern. Hochdrücken, langsam senken.")
        g("lateral_raise", "Seitheben", "Stehen, Hanteln seitlich. Arme bis Schulterhöhe heben, langsam senken.")
        g("cable_lateral", "Seitheben am Kabel", "Seitlich zum Zug, Griff in der fernen Hand. Bis Schulterhöhe heben.")
        g("lateral_raise_mc", "Seitheben Maschine", "Sitzen, Polster an den Oberarmen. Bis Schulterhöhe heben, langsam senken.")
        g("front_raise", "Frontheben", "Stehen, Hanteln vorn. Gerade bis Augenhöhe heben, langsam senken.")
        g("pushdown", "Trizepsdrücken am Kabel", "Zum Zug schauen, Ellbogen am Körper. Nach unten drücken bis gestreckt.")
        g("overhead_ext", "Trizeps über Kopf", "Rücken zum Zug, Hände hinter dem Kopf. Arme nach oben strecken.")
        g("skullcrusher", "French Press", "Flach liegen, Stange über dir. Zur Stirn beugen, wieder strecken.")
        g("dips", "Dips", "An den Holmen stützen, Arme gestreckt. Ellbogen beugen, hochdrücken.")
        g("assisted_dips", "Dips mit Unterstützung", "Auf das Polster knien. Absenken, hochdrücken. Mehr kg = leichter.")
        g("pushup", "Liegestütz", "Hände unter den Schultern, Körper gerade. Brust zum Boden, hochdrücken.")
        g("kb_press", "Kettlebell-Drücken", "Kettlebell an der Schulter. Über den Kopf drücken, kontrolliert senken.")
        // Pull
        g("lat_pulldown", "Latzug", "Sitzen, Knie unter dem Polster. Stange zur oberen Brust ziehen, langsam hoch.")
        g("close_pulldown", "Latzug eng", "Enger Griff. Zur Brust ziehen, Ellbogen nach unten, langsam hoch.")
        g("pullup", "Klimmzug", "Hängen, Handflächen weg. Kinn über die Stange ziehen, langsam ablassen.")
        g("chinup", "Klimmzug Untergriff", "Hängen, Handflächen zu dir. Kinn über die Stange, langsam ablassen.")
        g("assisted_pullup", "Klimmzug mit Unterstützung", "Auf das Polster knien. Hochziehen, langsam ablassen. Mehr kg = leichter.")
        g("cable_row", "Rudern am Kabel", "Sitzen, Brust raus, Arme lang. Griff zum Bauch ziehen, zurück.")
        g("row_machine", "Rudermaschine", "Brust ans Polster. Griffe nach hinten ziehen, Schulterblätter zusammen.")
        g("bb_row", "Langhantelrudern", "Vorbeugen, Rücken gerade. Stange zum Bauch ziehen, langsam senken.")
        g("db_row", "Kurzhantelrudern", "Knie und Hand auf der Bank. Hantel zur Hüfte ziehen, langsam senken.")
        g("tbar_row", "T-Bar-Rudern", "Über der Stange stehen, Rücken gerade. Griff zur Brust ziehen.")
        g("kb_row", "Kettlebell-Rudern", "Vorbeugen, Rücken gerade. Kettlebell zur Hüfte ziehen, senken.")
        g("face_pull", "Face Pull", "Seil auf Gesichtshöhe. Zum Gesicht ziehen, Ellbogen hoch und weit.")
        g("rear_delt", "Reverse Butterfly", "Gesicht zum Polster, Arme vorn. Weit nach hinten öffnen, zurück.")
        g("pullover", "Pullover am Kabel", "Zum Zug schauen, Arme lang. Stange gestreckt zu den Oberschenkeln.")
        g("bb_curl", "Langhantel-Curl", "Stehen, Stange an den Beinen. Zu den Schultern beugen, Ellbogen ruhig.")
        g("db_curl", "Kurzhantel-Curl", "Hanteln seitlich, Handflächen vorn. Hochbeugen, langsam senken.")
        g("hammer_curl", "Hammer-Curl", "Hanteln seitlich, Daumen oben. Hochbeugen, langsam senken.")
        g("cable_curl", "Curl am Kabel", "Zum Zug schauen, Stange unten. Hochbeugen, Ellbogen am Körper.")
        g("preacher_curl", "Scottcurl", "Arme aufs Polster. Griff hochbeugen, fast ganz strecken.")
        g("shrug", "Schulterheben", "Hanteln seitlich. Schultern zu den Ohren ziehen, langsam senken.")
        // Legs
        g("squat", "Kniebeuge", "Stange auf dem oberen Rücken. Zwischen die Fersen setzen, aufstehen.")
        g("front_squat", "Frontkniebeuge", "Stange vorn auf den Schultern, Ellbogen hoch. Runter, aufstehen.")
        g("goblet_squat", "Goblet Squat", "Gewicht vor der Brust halten. Tief beugen, aufstehen.")
        g("leg_press", "Beinpresse", "Rücken flach, Füße auf der Platte. Knie zur Brust, wegdrücken.")
        g("hack_squat", "Hackenschmidt", "Rücken ans Polster, Schultern unter die Polster. Runter, hochdrücken.")
        g("smith_squat", "Kniebeuge Multipresse", "Stange auf dem oberen Rücken. Runter, aufstehen.")
        g("lunge", "Ausfallschritt", "Nach vorn treten, hinteres Knie Richtung Boden, zurückdrücken.")
        g("split_squat", "Bulgarische Kniebeuge", "Hinterer Fuß auf der Bank. Gerade absenken, mit dem vorderen Bein hoch.")
        g("deadlift", "Kreuzheben", "Stange über Fußmitte, Rücken gerade. Aufstehen, genauso absetzen.")
        g("rdl", "Rumänisches Kreuzheben", "Stange an den Beinen. Hüfte nach hinten, Stange gleitet runter. Aufrichten.")
        g("db_rdl", "Rumänisches Kreuzheben KH", "Hanteln an den Beinen. Hüfte nach hinten, an den Beinen runter. Aufrichten.")
        g("kb_swing", "Kettlebell Swing", "Beugen, Kugel zwischen die Beine, Hüfte kräftig nach vorn. Arme locker.")
        g("hip_thrust", "Hip Thrust", "Oberer Rücken an der Bank, Stange auf der Hüfte. Hüfte hoch, anspannen.")
        g("glute_mc", "Gluteus-Maschine", "Fuß auf die Platte. Bein nach hinten oben drücken, langsam zurück.")
        g("leg_curl", "Beinbeuger liegend", "Bauchlage, Polster hinter den Knöcheln. Fersen zum Po, langsam zurück.")
        g("seated_leg_curl", "Beinbeuger sitzend", "Sitzen, Polster hinter den Knöcheln. Fersen nach unten ziehen.")
        g("leg_ext", "Beinstrecker", "Sitzen, Polster an den Schienbeinen. Beine strecken, langsam senken.")
        g("adductor", "Adduktoren", "Sitzen, Polster innen an den Knien. Beine zusammen, langsam öffnen.")
        g("abductor", "Abduktoren", "Sitzen, Polster außen an den Knien. Beine auseinander, langsam zurück.")
        g("calf_raise", "Wadenheben stehend", "Fußballen auf der Kante. Auf die Zehen, Fersen unter die Kante.")
        g("seated_calf", "Wadenheben sitzend", "Sitzen, Polster auf den Knien. Auf die Zehen, langsam senken.")
        g("step_up", "Step-up", "Fuß auf die Box. Hochsteigen bis du gerade stehst, langsam runter.")
        // Core and cardio
        g("plank", "Unterarmstütz (Sekunden)", "Unterarme und Zehen am Boden, Körper gerade wie ein Brett. Sekunden notieren.")
        g("crunch_mc", "Bauchmaschine", "Sitzen, Griffe halten. Brust zu den Knien rollen, langsam zurück.")
        g("cable_crunch", "Crunch am Kabel", "Zum Zug knien, Seil am Kopf. Nach unten einrollen, Ellbogen zu Knien.")
        g("hanging_raise", "Beinheben hängend", "An der Stange hängen. Knie oder Beine heben, ohne Schwung senken.")
        g("situp", "Sit-up", "Liegen, Knie gebeugt. Ganz aufrichten, langsam abrollen.")
        g("russian_twist", "Russian Twist", "Sitzen, zurücklehnen, Füße hoch. Gewicht von Seite zu Seite drehen.")
        g("back_ext", "Rückenstrecker", "Hüfte aufs Polster, Füße fest. Oberkörper senken, gerade aufrichten.")
        g("pallof", "Pallof Press", "Seitlich zum Zug, Griff an der Brust. Nach vorn drücken, nicht verdrehen.")
        g("farmer_walk", "Farmer's Walk", "Schweres Gewicht in jeder Hand. Aufrecht mit kleinen Schritten gehen.")
        g("treadmill", "Laufband (Minuten)", "Gehen oder laufen, so dass du noch reden kannst. Minuten notieren.")
        g("bike", "Fahrrad (Minuten)", "Sattel auf Hüfthöhe. Gleichmäßig treten. Minuten notieren.")
        g("rower", "Rudergerät (Minuten)", "Erst mit den Beinen drücken, dann zum Bauch ziehen. Minuten notieren.")
        g("stairs", "Stepper (Minuten)", "Gleichmäßig steigen, aufrecht bleiben. Minuten notieren.")
        g("jump_rope", "Seilspringen (Minuten)", "Kleine Sprünge auf den Zehen, Seil aus den Handgelenken. Minuten notieren.")
    }
}

/** Display name of an exercise in the current language. */
fun Exercise.label(): String = (if (L.de) GermanExercises.name(id) else null) ?: name
