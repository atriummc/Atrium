package io.github.atriummc.atrium.common.entity;

/** Entity with health and damage semantics. */
public interface LivingEntity extends Entity {
    double health();
    double maxHealth();
    void setHealth(double health);
    default boolean dead() { return health() <= 0; }
    void damage(double amount);
}
