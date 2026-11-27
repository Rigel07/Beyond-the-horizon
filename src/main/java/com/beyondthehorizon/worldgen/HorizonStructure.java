package com.beyondthehorizon.worldgen;

import com.beyondthehorizon.config.HorizonConfig;
import com.beyondthehorizon.location.LocationType;
import com.beyondthehorizon.location.Tier;
import com.beyondthehorizon.registry.ModStructures;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Estructura generica: el JSON indica la categoria ("location"). Decide si hay localizacion
 * en esta celda (probabilidad configurable), su rareza, tamano y variante.
 */
public class HorizonStructure extends Structure {
    public static final Codec<HorizonStructure> CODEC = RecordCodecBuilder.<HorizonStructure>mapCodec(instance ->
            instance.group(settingsCodec(instance), Codec.STRING.fieldOf("location").forGetter(s -> s.type.id()))
                    .apply(instance, HorizonStructure::new)).codec();

    private final LocationType type;

    public HorizonStructure(StructureSettings settings, String location) {
        super(settings);
        this.type = LocationType.byId(location);
    }

    public LocationType locationType() {
        return type;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.HORIZON.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        HorizonConfig.Category cfg = HorizonConfig.CATEGORIES.get(type);
        if (!cfg.enabled.get()) return Optional.empty();

        // Las tres primeras tiradas son iguales para todas las categorias de esta celda.
        WorldgenRandom wr = ctx.random();
        double gRoll = wr.nextDouble(), cRoll = wr.nextDouble(), tRoll = wr.nextDouble();
        if (gRoll >= HorizonConfig.GLOBAL_CHANCE.get() || cRoll >= cfg.chance.get()) return Optional.empty();
        double leg = HorizonConfig.LEGENDARY_CHANCE.get();
        Tier tier = tRoll < leg ? Tier.LEGENDARY : (tRoll < leg + HorizonConfig.RARE_CHANCE.get() ? Tier.RARE : Tier.COMMON);

        ChunkPos cp = ctx.chunkPos();
        int cx = cp.getMiddleBlockX(), cz = cp.getMiddleBlockZ();
        RandomSource r = RandomSource.create(ctx.seed() * 31L + cp.toLong() * 0x9E3779B97F4A7C15L + type.ordinal() * 7919L);

        int minR = Math.min(cfg.minRadius.get(), cfg.maxRadius.get());
        int maxR = Math.max(cfg.minRadius.get(), cfg.maxRadius.get());
        int radius = (int) Math.round((minR + r.nextInt(maxR - minR + 1)) * tier.scale);
        radius = Mth.clamp(radius, 32, (int) (112 / type.extent()));

        ChunkGenerator gen = ctx.chunkGenerator();
        LevelHeightAccessor ha = ctx.heightAccessor();
        RandomState rs = ctx.randomState();
        int surfC = gen.getBaseHeight(cx, cz, Heightmap.Types.WORLD_SURFACE_WG, ha, rs);
        int floorC = gen.getBaseHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, ha, rs);
        int sea = gen.getSeaLevel();
        if (type != LocationType.FLOATING_ISLANDS && (surfC != floorC || surfC <= sea)) return Optional.empty();
        if (type == LocationType.GREAT_CAVERN && surfC < 66) return Optional.empty();

        int baseY = surfC;
        if (type.maxSpread() > 0) {
            int min = floorC, max = floorC, n = 1, wet = 0;
            long sum = floorC;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4.0;
                int sx = cx + (int) (Math.cos(a) * radius * 0.6), sz = cz + (int) (Math.sin(a) * radius * 0.6);
                int h = gen.getBaseHeight(sx, sz, Heightmap.Types.WORLD_SURFACE_WG, ha, rs);
                int f = gen.getBaseHeight(sx, sz, Heightmap.Types.OCEAN_FLOOR_WG, ha, rs);
                if (h != f) wet++;
                min = Math.min(min, f);
                max = Math.max(max, f);
                sum += f;
                n++;
            }
            if (wet > 2 || max - min > type.maxSpread()) return Optional.empty();
            baseY = (int) (sum / n);
        }

        int height, extra = 0, minY, maxY;
        switch (type) {
            case HOLLOW_MOUNTAIN -> {
                height = Math.min(135, (int) ((80 + r.nextInt(36)) * (0.9 + 0.15 * tier.ordinal())));
                minY = baseY - 30;
                maxY = baseY + height + 8;
            }
            case HIDDEN_VALLEY -> {
                height = 46 + r.nextInt(26) + tier.ordinal() * 6;
                minY = baseY - 14;
                maxY = baseY + height + 14;
            }
            case FLOATING_ISLANDS -> {
                extra = Mth.clamp(Math.max(baseY + 55, 125) + r.nextInt(30), 110, 235);
                height = Mth.clamp((int) (radius * 0.42), 24, 48) * 85 / 100 + 10;
                minY = baseY - 40;
                maxY = extra + 40;
            }
            case GREAT_CAVERN -> {
                extra = Math.max(-28, Math.min(baseY - 48, 22) - r.nextInt(20));
                height = baseY - extra;
                minY = -56;
                maxY = baseY + 40;
            }
            case PLATEAU -> {
                height = 36 + r.nextInt(22) + tier.ordinal() * 4;
                minY = baseY - 14;
                maxY = baseY + height + 10;
            }
            default -> {
                height = (int) (radius * 0.72);
                minY = baseY - 14;
                maxY = baseY + height + 14;
            }
        }
        minY = Math.max(ha.getMinBuildHeight() + 1, minY);
        maxY = Math.min(ha.getMaxBuildHeight() - 2, maxY);
        int ext = (int) (radius * type.extent()) + 1;
        BoundingBox box = new BoundingBox(cx - ext, minY, cz - ext, cx + ext, maxY, cz + ext);
        HorizonPiece piece = new HorizonPiece(type, tier, cx, cz, baseY, radius, height, r.nextInt(3), extra, r.nextLong(), box);
        return Optional.of(new GenerationStub(new BlockPos(cx, baseY, cz), builder -> builder.addPiece(piece)));
    }
}
