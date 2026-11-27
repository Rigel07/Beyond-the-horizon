package com.beyondthehorizon.location;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;

/**
 * Genera nombres de forma determinista a partir de una semilla. El texto real vive en los
 * archivos de idioma (es_es / en_us), asi que el mismo descubrimiento se ve en el idioma del jugador.
 */
public final class NameGenerator {
    private NameGenerator() {}

    public static final int NOUNS = 6, ADJECTIVES = 10, COMPLEMENTS = 12;

    /** Genero gramatical de cada sustantivo (true = femenino), en el orden de LocationType. */
    private static final boolean[][] FEMININE = {
            {false, true, false, true, false, true},
            {false, false, true, false, false, true},
            {true, false, false, false, true, false},
            {true, false, true, false, true, false},
            {true, false, true, false, false, true},
            {false, true, false, false, true, false}
    };

    public static MutableComponent generate(LocationType type, long seed) {
        RandomSource r = RandomSource.create(seed ^ (type.ordinal() * 0x9E3779B97F4A7C15L));
        r.nextInt();
        int noun = r.nextInt(NOUNS);
        int adj = r.nextInt(ADJECTIVES);
        int comp = r.nextInt(COMPLEMENTS);
        int pattern = r.nextInt(100) < 55 ? 0 : 1;
        boolean fem = FEMININE[type.ordinal()][noun];
        Component article = Component.translatable("bth.name.article." + (fem ? "f" : "m"));
        Component nounC = Component.translatable("bth.name.noun." + type.id() + "." + noun);
        Component adjC = Component.translatable("bth.name.adj." + adj + "." + (fem ? "f" : "m"));
        Component compC = Component.translatable("bth.name.comp." + comp);
        return Component.translatable("bth.name.pattern." + pattern, article, nounC, adjC, compC);
    }
}
