package net.chriskatze.katzencraftmetals.gem;

import net.chriskatze.katzencraftmetals.item.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

/**
 * Authoritative catalog of the 11 gemstone types, their dropped item forms,
 * crystal silhouette shapes, default drop bounds, and subtle glow levels.
 */
public enum GemType {
    DIAMOND("diamond", "Diamond", "Diamant", true, () -> Items.DIAMOND, 1, 2, CrystalShape.SPIRE, 4),
    EMERALD("emerald", "Emerald", "Smaragd", true, () -> Items.EMERALD, 1, 1, CrystalShape.PRISM, 3),
    JADE("jade", "Jade", "Jade", false, () -> ModItems.JADE_GEM.get(), 1, 1, CrystalShape.PRISM, 2),
    AQUAMARINE("aquamarine", "Aquamarine", "Aquamarin", false, () -> ModItems.AQUAMARINE_GEM.get(), 1, 1, CrystalShape.SPEAR, 3),
    SAPPHIRE("sapphire", "Sapphire", "Saphir", false, () -> ModItems.SAPPHIRE_GEM.get(), 1, 1, CrystalShape.SPIRE, 3),
    TOPAZ("topaz", "Topaz", "Topas", false, () -> ModItems.TOPAZ_GEM.get(), 1, 1, CrystalShape.CLUSTER, 4),
    OPAL("opal", "Opal", "Opal", false, () -> ModItems.OPAL_GEM.get(), 1, 1, CrystalShape.CLUSTER, 4),
    ONYX("onyx", "Onyx", "Onyx", false, () -> ModItems.ONYX_GEM.get(), 1, 1, CrystalShape.CLUSTER, 1),
    CITRINE("citrine", "Citrine", "Citrin", false, () -> ModItems.CITRINE_GEM.get(), 1, 1, CrystalShape.CLUSTER, 4),
    TOURMALINE("tourmaline", "Tourmaline", "Turmalin", false, () -> ModItems.TOURMALINE_GEM.get(), 1, 1, CrystalShape.SPEAR, 3),
    AMETHYST("amethyst", "Amethyst", "Amethyst", true, () -> Items.AMETHYST_SHARD, 1, 1, CrystalShape.SPIRE, 3);

    public enum CrystalShape {
        SPIRE("spire"),
        PRISM("prism"),
        SPEAR("spear"),
        CLUSTER("cluster");

        private final String suffix;

        CrystalShape(String suffix) {
            this.suffix = suffix;
        }

        public String parentModel() {
            return "block/gem_crystal_" + suffix + "_3d";
        }
    }

    private final String id;
    private final String enName;
    private final String deName;
    private final boolean vanilla;
    private final Supplier<Item> gemSupplier;
    private final int defaultMinDrops;
    private final int defaultMaxDrops;
    private final CrystalShape shape;
    private final int lightLevel;

    GemType(
            String id,
            String enName,
            String deName,
            boolean vanilla,
            Supplier<Item> gemSupplier,
            int defaultMinDrops,
            int defaultMaxDrops,
            CrystalShape shape,
            int lightLevel
    ) {
        this.id = id;
        this.enName = enName;
        this.deName = deName;
        this.vanilla = vanilla;
        this.gemSupplier = gemSupplier;
        this.defaultMinDrops = defaultMinDrops;
        this.defaultMaxDrops = defaultMaxDrops;
        this.shape = shape;
        this.lightLevel = lightLevel;
    }

    public String id() { return id; }
    public String enName() { return enName; }
    public String deName() { return deName; }
    public boolean vanilla() { return vanilla; }
    public Item gemItem() { return gemSupplier.get(); }
    public int defaultMinDrops() { return defaultMinDrops; }
    public int defaultMaxDrops() { return defaultMaxDrops; }
    public CrystalShape shape() { return shape; }
    public int lightLevel() { return lightLevel; }
}
