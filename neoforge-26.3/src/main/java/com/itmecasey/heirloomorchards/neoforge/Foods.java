package com.itmecasey.heirloomorchards.neoforge;

import java.util.ArrayList;
import java.util.List;

/** Everything that can be eaten or drunk, with its default hunger and saturation. The config holds the numbers in use. */
public final class Foods {
    /** {@code empty} is the container a drink leaves, or null. */
    public record Food(String id, int nutrition, float saturation, boolean drink, String empty) {
    }

    public static final List<Food> ALL = new ArrayList<>();

    static {
        // fresh fruit: a little less than a snack
        for (String id : ("pear plum peach apricot sweet_cherry sour_cherry orange lemon lime grapefruit fig pomegranate persimmon "
                + "mulberry olive avocado mango banana_bunch date green_apple yellow_apple russet_apple crab_apple carob_pod coffee_cherry")
                .split(" ")) {
            ALL.add(new Food(id, 3, 2, false, null));
        }
        for (String id : ("pomegranate_split dried_apple dried_apricot dried_cherry dried_date dried_fig dried_mango dried_peach dried_pear "
                + "dried_persimmon prune banana_chips shelled_almond shelled_chestnut shelled_hazelnut shelled_pecan shelled_pistachio "
                + "shelled_walnut").split(" ")) {
            ALL.add(new Food(id, 3, 2, false, null));
        }
        for (String id : ("apple pear plum peach apricot cherry orange lemon lime grapefruit mulberry mango pomegranate").split(" ")) {
            ALL.add(new Food(id + "_juice", 2, 2, true, "minecraft:glass_bottle"));
        }
        ALL.add(new Food("apple_cider", 2, 2, true, "empty_apple_cider"));
        ALL.add(new Food("perry", 2, 2, true, "empty_perry"));
        ALL.add(new Food("maple_syrup", 3, 2, true, "empty_maple_syrup"));
    }

    private Foods() {
    }

    static Food of(String id) {
        for (Food food : ALL) {
            if (food.id().equals(id)) {
                return food;
            }
        }
        return null;
    }
}
