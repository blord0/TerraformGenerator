package org.terraform.spigot.v26_4;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Thick mist and a low cloud layer for the celestial realm. The client fades
 * from one biome's values to the next as it crosses the border.
 */
final class HeavenAtmosphere {
    private HeavenAtmosphere() {
    }

    static void apply(@NotNull EnvironmentAttributeMap.Builder attributes) {
        // Rose mist under a golden pink sky, over the colours of the biome type
        attributes.set(EnvironmentAttributes.FOG_COLOR, new Vector3f(1f, 0.86f, 0.8f));
        attributes.set(EnvironmentAttributes.SKY_COLOR, new Vector3f(1f, 0.74f, 0.72f));
        attributes.set(EnvironmentAttributes.FOG_START_DISTANCE, 32f);
        attributes.set(EnvironmentAttributes.FOG_END_DISTANCE, 160f);
        attributes.set(EnvironmentAttributes.SKY_FOG_END_DISTANCE, 256f);
        attributes.set(EnvironmentAttributes.CLOUD_FOG_END_DISTANCE, 768f);
        attributes.set(EnvironmentAttributes.CLOUD_HEIGHT, 112.33f);
        attributes.set(EnvironmentAttributes.CLOUD_COLOR, new Vector4f(1f, 0.9f, 0.86f, 0.92f));
        attributes.set(EnvironmentAttributes.AMBIENT_PARTICLES, AmbientParticle.of(ParticleTypes.CHERRY_LEAVES, 0.04f));
    }
}
