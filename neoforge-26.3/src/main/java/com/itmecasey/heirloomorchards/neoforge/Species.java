package com.itmecasey.heirloomorchards.neoforge;

/** Every tree: its wood set, growth shape, the climate it likes and the fruit it can bear (blocks named {@code hanging_<fruit>}). */
public enum Species {
    APPLE("pomewood", Shape.ROUND, 0.2F, 0.9F, "apple_red=minecraft:apple", "apple_green=green_apple", "apple_yellow=yellow_apple",
            "apple_russet=russet_apple", "apple_crab=crab_apple"),
    PEAR("pomewood", Shape.TALL_OVAL, 0.2F, 0.9F, "pear"),
    PLUM("stonefruit", Shape.ROUND, 0.2F, 0.9F, "plum"),
    PEACH("stonefruit", Shape.SPREADING, 0.5F, 1.2F, "peach"),
    APRICOT("stonefruit", Shape.SPREADING, 0.5F, 1.2F, "apricot"),
    CHERRY("stonefruit", Shape.ROUND, 0.2F, 0.9F, "sweet_cherry", "sour_cherry"),
    ORANGE("citrus", Shape.DENSE_BALL, 0.7F, 2.0F, "orange"),
    LEMON("citrus", Shape.SMALL_BALL, 0.7F, 2.0F, "lemon"),
    LIME("citrus", Shape.SMALL_BALL, 0.7F, 2.0F, "lime"),
    GRAPEFRUIT("citrus", Shape.DENSE_BALL, 0.7F, 2.0F, "grapefruit"),
    FIG("orchardwood", Shape.LOW_WIDE, 0.7F, 2.0F, "fig"),
    POMEGRANATE("pomewood", Shape.SHRUB, 0.7F, 2.0F, "pomegranate"),
    PERSIMMON("orchardwood", Shape.ROUND, 0.5F, 1.2F, "persimmon"),
    MULBERRY("orchardwood", Shape.LOW_WIDE, 0.2F, 1.2F, "mulberry"),
    OLIVE("orchardwood", Shape.TWISTED, 0.7F, 2.0F, "olive"),
    AVOCADO("tropical", Shape.TALL, 0.9F, 2.0F, "avocado"),
    MANGO("tropical", Shape.DOME, 0.9F, 2.0F, "mango"),
    BANANA(null, Shape.BANANA, 0.9F, 2.0F, "banana=banana_bunch"),
    COCONUT("palm", Shape.PALM, 0.8F, 2.0F, "coconut"),
    DATE("palm", Shape.PALM, 0.9F, 2.0F, "date"),
    WALNUT("nutwood", Shape.LARGE, 0.2F, 1.2F, "walnut"),
    ALMOND("nutwood", Shape.SMALL, 0.7F, 2.0F, "almond"),
    HAZELNUT("nutwood", Shape.SHRUB, 0.2F, 0.9F, "hazelnut"),
    PECAN("nutwood", Shape.TALL, 0.5F, 1.2F, "pecan"),
    CHESTNUT("nutwood", Shape.LARGE, 0.2F, 0.9F, "chestnut=chestnut_burr"),
    PISTACHIO("nutwood", Shape.SMALL, 0.7F, 2.0F, "pistachio"),
    CACAO("tropical", Shape.SHRUB, 0.9F, 2.0F, "cacao=minecraft:cocoa_beans"),
    COFFEE("tropical", Shape.SHRUB, 0.9F, 2.0F, "coffee=coffee_cherry"),
    CINNAMON("cinnamon", Shape.SLIM, 0.9F, 2.0F),
    MAPLE("maple", Shape.LARGE, 0.2F, 0.9F),
    RUBBER("rubberwood", Shape.TALL, 0.9F, 2.0F),
    CAROB("orchardwood", Shape.DOME, 0.7F, 2.0F, "carob=carob_pod");

    /** Trunk height, canopy radius and canopy half height. */
    public enum Shape {
        ROUND(4, 2.0, 1.6), TALL_OVAL(5, 1.8, 2.4), SPREADING(3, 3.0, 1.2), SMALL_BALL(3, 1.7, 1.5), DENSE_BALL(3, 2.3, 2.0),
        LOW_WIDE(2, 3.0, 1.2), SHRUB(1, 1.7, 1.2), TALL(6, 2.0, 1.8), LARGE(6, 3.2, 2.3), DOME(5, 3.4, 1.8), SLIM(5, 1.3, 2.2),
        TWISTED(4, 2.3, 1.4), SMALL(3, 1.8, 1.4), PALM(6, 3.0, 1.0), BANANA(1, 0, 0);

        final int trunk;
        final double radius;
        final double height;

        Shape(int trunk, double radius, double height) {
            this.trunk = trunk;
            this.radius = radius;
            this.height = height;
        }
    }

    /** A hanging fruit block's name after {@code hanging_}, and the item picking it gives. */
    public record Fruit(String block, String item) {
    }

    final String wood;
    final Shape shape;
    final float minTemperature;
    final float maxTemperature;
    final Fruit[] fruits;

    Species(String wood, Shape shape, float minTemperature, float maxTemperature, String... fruits) {
        this.wood = wood;
        this.shape = shape;
        this.minTemperature = minTemperature;
        this.maxTemperature = maxTemperature;
        this.fruits = new Fruit[fruits.length];
        for (int i = 0; i < fruits.length; i++) {
            String[] parts = fruits[i].split("=");
            this.fruits[i] = new Fruit(parts[0], parts.length > 1 ? parts[1] : parts[0]);
        }
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Trees of one family pollinate each other; the rest only their own kind. */
    public String family() {
        return switch (this) {
            case APPLE, PEAR -> "pome";
            case PLUM, PEACH, APRICOT, CHERRY -> "stone";
            case ORANGE, LEMON, LIME, GRAPEFRUIT -> "citrus";
            case WALNUT, PECAN, HAZELNUT, CHESTNUT -> "nut";
            default -> id();
        };
    }

    public Fruit[] fruits() {
        return fruits.clone();
    }

    public boolean bearsFruit() {
        return fruits.length > 0;
    }
}
