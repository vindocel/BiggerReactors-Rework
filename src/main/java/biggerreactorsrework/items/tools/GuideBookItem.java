package biggerreactorsrework.items.tools;

import biggerreactorsrework.BiggerReactors;
import biggerreactorsrework.core.registry.RegisterItem;
//? if >=26.1 {
import biggerreactorsrework.core.registry.RegistryIds;
//?}

/** The operations manual. */
public final class GuideBookItem extends steelframe.api.guide.GuideBookItem {
    @RegisterItem(name = "guide_book")
    //? if >=26.1 {
    public static final GuideBookItem INSTANCE = RegistryIds.named("guide_book", () -> new GuideBookItem(RegistryIds.item(new Properties())));
    //?} else {
    /*public static final GuideBookItem INSTANCE = new GuideBookItem(new Properties());
    *///?}

    private GuideBookItem(Properties properties) {
        super(properties.stacksTo(1), BiggerReactors.modid + ":guide");
    }
}
