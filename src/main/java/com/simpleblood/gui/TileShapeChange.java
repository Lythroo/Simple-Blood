package com.simpleblood.gui;

import com.simpleblood.Lang;
import com.simpleblood.SimpleBloodConfig;
import com.simpleblood.surface.BloodSurfaces;
import com.simpleblood.surface.SavedStains;
import com.simpleblood.surface.store.StainStore;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

public final class TileShapeChange {

    private TileShapeChange() {}

    public record Reshape(boolean pixelSize, boolean shapes) {
        public static final Reshape NONE = new Reshape(false, false);
        public static final Reshape PIXEL_SIZE = new Reshape(true, false);
        public static final Reshape SHAPES = new Reshape(false, true);

        public boolean any() {
            return pixelSize || shapes;
        }

        Reshape and(Reshape other) {
            return new Reshape(pixelSize || other.pixelSize, shapes || other.shapes);
        }
    }

    private static List<Runnable> gathered;
    private static Reshape gatheredKind = Reshape.NONE;

    public static Reshape reshapes(SimpleBloodConfig from, SimpleBloodConfig to) {
        if (from == null || to == null) return Reshape.NONE;
        return new Reshape(from.surfaces.resolution != to.surfaces.resolution, from.surfaces.detailedShapes != to.surfaces.detailedShapes);
    }

    public static void request(Reshape kind, Runnable change) {
        if (gathered != null) {
            gathered.add(change);
            gatheredKind = gatheredKind.and(kind);
            return;
        }
        confirm(kind, () -> {
            change.run();
            BloodSurfaces.unloadAll();
        });
    }

    public static void confirm(Reshape kind, Runnable action) {
        confirm(kind, action, () -> {});
    }

    private static void confirm(Reshape kind, Runnable action, Runnable cancel) {
        if (!kind.any() || !SavedStains.anyBloodSaved()) {
            action.run();
            return;
        }
        List<ChoiceScreen.Choice> choices = new ArrayList<>(3);
        String text;
        if (kind.pixelSize()) {
            text = Lang.t("simpleblood.gui.confirm_reshape.text_pixel_size")
                    + (kind.shapes() ? " " + Lang.t("simpleblood.gui.confirm_reshape.shapes_too") : "");
            choices.add(new ChoiceScreen.Choice(Lang.t("simpleblood.gui.confirm_reshape.resize"),
                    () -> chosen(StainStore.OtherSizes.RESIZE, action)));
            choices.add(new ChoiceScreen.Choice(Lang.t("simpleblood.gui.confirm_reshape.keep"),
                    () -> chosen(StainStore.OtherSizes.KEEP, action)));
        } else {
            text = Lang.t("simpleblood.gui.confirm_reshape.text_shapes");
            choices.add(new ChoiceScreen.Choice(Lang.t("simpleblood.gui.confirm_reshape.keep"), () -> chosen(null, action)));
        }
        choices.add(new ChoiceScreen.Choice(Lang.t("simpleblood.gui.confirm_reshape.cancel"), cancel));
        Minecraft mc = Minecraft.getInstance();
        Screens.open(mc, new ChoiceScreen(Lang.t("simpleblood.gui.confirm_reshape.title"), text, choices, Screens.current(mc)));
    }

    private static void chosen(StainStore.OtherSizes otherSizes, Runnable action) {
        if (otherSizes != null) SavedStains.otherSizes(otherSizes);
        action.run();
        BloodSurfaces.unloadAll();
    }

    public static void reset(Runnable resetAll, Runnable undo, Runnable done) {
        List<Runnable> shape = new ArrayList<>();
        gathered = shape;
        gatheredKind = Reshape.NONE;
        Reshape kind;
        try {
            resetAll.run();
        } finally {
            gathered = null;
            kind = gatheredKind;
            gatheredKind = Reshape.NONE;
        }
        confirm(kind, () -> {
            shape.forEach(Runnable::run);
            if (!shape.isEmpty()) BloodSurfaces.unloadAll();
            done.run();
        }, undo);
    }
}
