# BlobFit sounds v2: the ladder

One WAV per sound (22050 Hz, mono, 16 bit), named by key: click, set_ok, error, xp, level_up, pr,
trophy_bronze, trophy_silver, trophy_gold, trophy_platinum, egg_hatch, rest_over.

`sounds.json` holds every event. The synth model is the same as v1 (described below), and `synth.py` regenerates all files.

Rules: one key (C major, only C E G), one rising motif C6 E6 G6 C7 E7 G7 C8, up is good and down is bad,
bigger moments add layers (thin pulse, round pulse, triangle bass, noise), frequent sounds stay quiet and short.
Tiers: T0 click, T1 set_ok and error, T2 xp, T3 level_up and pr, T4 trophies, T5 egg_hatch, plus rest_over as the alert.
Full research and reasoning: the "BlobFit sound system" doc.
