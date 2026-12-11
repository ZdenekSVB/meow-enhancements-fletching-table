package dev.meow.fletching;

/** The arrow visible to clients on a projectile or a player drawing a bow. */
public interface ArrowAppearance {
    ArrowParts meow$visibleArrow();

    /** Extra launch or in-flight speed this arrow got from its vane; impact damage ignores it. */
    default float meow$vaneBoost() { return 1; }
}
