package dev.meow.fletching;

/** Transient provenance for a detached stack supplied to a weapon. Copies and saved stacks do not inherit it. */
public interface QuiverAmmo {
    void meow$setSupply(Quiver.Supply source);
    Quiver.Supply meow$getSupply();
}
