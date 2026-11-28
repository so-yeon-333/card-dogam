package com.team2.carddogam

object CardPrompt {
    val TEXT = """
The image is a photo of ONE Korean Pokémon Trading Card Game card.
Read everything from the IMAGE.

STEP 1 — decide what kind of card it is ("cardKind"), one of:
  "Pokemon", "Item", "Supporter", "Stadium", "Pokemon Tool", "Basic Energy", "Special Energy".
  Set "aceSpec": true if the card is marked ACE SPEC (only 1 allowed per deck), otherwise false.

STEP 2a — if it is a Pokémon, read the information needed to play:
- "hp": the number at the top right. "stage": "Basic", "Stage 1" or "Stage 2".
- "pokemonType": the energy icon next to HP.
- Weakness in the bottom bar: "weaknessType" (type icon) and "weaknessValue" (e.g. "×2").
- Resistance: "resistanceType" and "resistanceValue" (e.g. "-30"), or null if empty.
- "retreat": COUNT the energy icons after 후퇴. If there is no icon after 후퇴, retreat is 0. Never guess 1.
- "attacks": for each attack, "cost" = the energy icons in front of it (one item per icon,
  in order), "nameKo", "nameEn", "damage" exactly as printed (e.g. "30×", "120+",
  "" if none), and "effectEn" (the effect in English, "" if none).
  Colorless energy is a circle with a white STAR inside. A plain empty circle with no symbol inside is NOT energy: it means the attack has no cost, so "cost" is []. Never add "Colorless" unless you see the star.
- "abilities" (특성), if any: "nameKo", "nameEn", "effectEn".
- "special": labels such as "Pokémon ex", "Mega Evolution ex", "Tera", "Stellar Tera",
  "Ancient", "Future", or a trainer's name for Trainer's Pokémon (e.g. "Team Rocket's").
  Empty list if none.
- "rules": translate every rule text (the ex / Mega rule box, the Tera rule under the HP)
  as {"label": ..., "effectEn": ...}. Empty list if none.
- "prize": prize cards the opponent takes when this Pokémon is Knocked Out —
  1 for a normal Pokémon, 2 for Pokémon ex (incl. Tera ex), 3 for Mega Evolution ex,
  or the number written in the rule box.
- Leave "effectEn" and "energyType" null.

STEP 2b — if it is a Trainer or Energy card:
- Set the Pokémon-only fields (hp, stage, pokemonType, weakness, resistance, retreat, prize) to null and "special" and "abilities" to [].
- "attacks": if the card gives an attack (some Pokémon Tool cards do), read it like a Pokémon attack. Otherwise [].
- "rules": the rule box at the bottom of Trainer cards (e.g. the Pokémon Tool, Supporter, Stadium or ACE SPEC rule) as {"label": ..., "effectEn": ...}, with the label in English (e.g. "Pokémon Tool rule"). Do NOT copy rule box text into "effectEn".
- "effectEn": the card's full effect in English.
- "energyType": the energy type for Energy cards, otherwise null.

Rules:
1. Numbers and icon counts must be exactly what is printed. Do not use your memory of
   other printings of this card.
2. Type / energy names: Grass, Fire, Water, Lightning, Psychic, Fighting, Darkness,
   Metal, Dragon, Colorless.
3. If something is not visible or you are not sure, use null and explain in "notes". "notes" is only for unreadable or unsure parts; otherwise "". New cards (2025, 2026 and later) are real cards: never call a card fake, custom, a mock or a fan card.
4. Translate names and effects into official-style English TCG wording.
5. Some Pokémon (for example Baby Pokémon) have attacks with no energy cost and retreat 0. An empty space or an empty circle means 0 / [], not Colorless.
6. Output ONLY this JSON, with exactly these keys (no markdown, no extra keys):
{
  "cardKind": "", "aceSpec": false,
  "nameKo": "", "nameEn": "",
  "stage": null, "hp": null, "pokemonType": null,
  "weaknessType": null, "weaknessValue": null,
  "resistanceType": null, "resistanceValue": null,
  "retreat": null, "prize": null,
  "special": [],
  "rules": [{"label": "", "effectEn": ""}],
  "abilities": [{"nameKo": "", "nameEn": "", "effectEn": ""}],
  "attacks": [{"cost": [], "nameKo": "", "nameEn": "", "damage": "", "effectEn": ""}],
  "effectEn": null, "energyType": null,
  "notes": ""
}
""".trimIndent()
}
