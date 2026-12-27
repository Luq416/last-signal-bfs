package de.tum.cit.fop.platformer;

/** The five relay sites, radio exchanges and location-specific field instructions. */
enum Campaign {
    FIRST_LIGHT("first-light", "First light",
            "Kit   /   East roof online. Anyone out there?",
            "Jo   /   Yes! The surge scrambled our patrol bots."),
    SWITCHYARD("switchyard", "Switchyard",
            "Jo   /   The clinic can hear us. The line still hums.",
            "Kit   /   I'll isolate the fault at the substation."),
    SUBSTATION("substation", "Substation",
            "Kit   /   Power is steady. The skybridge is gone.",
            "Jo   /   Use your dash pack. I'll count you in."),
    SKYBRIDGE("skybridge", "Skybridge",
            "Jo   /   Five shelters are waiting on this channel.",
            "Kit   /   One last key. Keep the mic open."),
    BEACON("beacon", "Beacon hill",
            "Jo   /   East stairs clear. Follow the light!",
            "Kit   /   I hear the whole city answering.");

    final String file;
    final String title;
    final String firstLine;
    final String reply;

    /** Keeps story text independent of the course file format. */
    Campaign(String file, String title, String firstLine, String reply) {
        this.file = file;
        this.title = title;
        this.firstLine = firstLine;
        this.reply = reply;
    }

    /** Returns the numbered relay name shared by menus and the in-game radio. */
    String label() {
        return "0" + (ordinal() + 1) + "   " + title;
    }

    /** Selects a short hint before each obstacle, including the player's current bindings. */
    String hint(double x, boolean hasKey, String jump, String drop, String dash) {
        return switch (this) {
            case FIRST_LIGHT -> {
                if (x < 4) yield "Find the key, then the flag. Bonus chest left.";
                if (x < 8) yield jump + " onto the step. " + drop + " drops through planks.";
                if (x >= 20 && !hasKey) yield "Missed the key? Jump onto the planks to your left.";
                if (x >= 20 && x < 25) yield "Optional archive below. Three fragments open it.";
                if (!hasKey) yield "Jump onto the planks for the relay key.";
                if (x < 21) yield drop + " drops through planks. The flag is now open.";
                yield "Climb to the flag. The arrow boosts your speed.";
            }
            case SWITCHYARD -> x < 5 ? "Bonus chest left. Moving decks lead to a bonus."
                    : x < 13 ? "Stay on the bridge or try the lift above."
                    : x < 22 ? "Hearts restore a life. Jump over the spikes."
                    : x < 28 ? "Wait for the patrol to turn, then jump."
                    : !hasKey ? "The relay key is on the raised planks." : "Clear the double spikes.";
            case SUBSTATION -> x < 13 ? "Stay on the bridge. Sentries chase on sight."
                    : x < 21 ? "Shield blocks one hit. Flat is safe. Zigzag shocks."
                    : x < 29 ? "Jump onto the planks above the sentry."
                    : !hasKey ? "Climb above the power line for the key." : "Flat is safe. ! warns. Zigzag shocks.";
            case SKYBRIDGE -> x < 9 ? "Practice here. Run right, press " + jump + " + " + dash + "."
                    : x < 16 ? "Guards hop every 2s. Let your dash recharge."
                    : x < 28 ? "Hold right. At the edge press " + jump + " + " + dash + "."
                    : !hasKey && x >= 38 ? "Key on the planks. Jump back left if you missed it."
                    : "Jump when the guard lands. Dash gives no armor.";
            case BEACON -> x < 28 ? "Cross the yard. Save the shield for the sentry."
                    : x < 44 ? "Cross on the flat line. Wait for the guard to land."
                    : x < 52 ? "Hold right. At the edge press " + jump + " + " + dash + "."
                    : !hasKey ? "Take the final key from the planks." : "Reach the mast and bring us on air.";
        };
    }
}
