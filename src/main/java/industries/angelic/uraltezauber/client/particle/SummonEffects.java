package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.client.render.SpellColours;

/** A seal opens beneath the summon, shedding a short spiral of its element as it fades. */
@SideOnly(Side.CLIENT)
public final class SummonEffects {

    public static void arrive(SpellDefinition spell, double x, double y, double z, double radius) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || !(radius > 0 && radius <= 3)) return;
        mc.effectRenderer.addEffect(new Seal(mc.theWorld, spell, x, y, z, radius, mc.gameSettings.particleSetting));
    }

    /** One batched particle per creature, even for a full swarm. */
    private static final class Seal extends EntityFX {

        private final SpellElement element;
        private final float[] colour, glow;
        private final double radius, phase;
        private final int wisps;
        private final IIcon smoke;

        Seal(World world, SpellDefinition spell, double x, double y, double z, double radius, int setting) {
            super(world, x, y, z);
            this.radius = radius;
            element = spell.getElement();
            colour = SpellColours.colour(spell.getId());
            glow = SpellColours.glow(spell.getId());
            phase = rand.nextDouble() * 2 * Math.PI;
            smoke = SmokeBombEffects.randomCloudIcon(world);
            wisps = (int) (3 + 10 * radius) >> setting;
            particleMaxAge = 14 + (int) (6 * radius);
            boundingBox.setBounds(x - radius, y, z - radius, x + radius, y + radius * 2, z + radius);
        }

        @Override
        public void onUpdate() {
            if (++particleAge >= particleMaxAge) setDead();
        }

        @Override
        public int getFXLayer() {
            return 1;
        }

        @Override
        public void renderParticle(Tessellator t, float partial, float rx, float rz, float ryz, float rxy, float rxz) {
            double age = particleAge + partial;
            double life = age / particleMaxAge;
            double x = posX - interpPosX, y = posY - interpPosY + .035, z = posZ - interpPosZ;
            float near = (float) Math.min(1, (x * x + y * y + z * z) * .55);
            float alpha = near * (float) Math.min(1, (1 - life) * 2);
            double ease = Math.max(0, 1 - age / 7);
            double r = radius * (1 - .86 * ease * ease * ease + .09 * life);
            t.setBrightness(0xf000f0);
            if (life < .78) {
                float opacity = near * (float) Math.min(1, (.78 - life) * 3);
                double turn = phase + life * 1.24;
                band(t, x, y, z, r, turn, opacity, false);
                if (radius > .8) {
                    // Two inscribed squares, turning together like the workbench seal.
                    band(t, x, y + .006, z, r * .94, -turn, opacity, true);
                    band(t, x, y + .006, z, r * .94, Math.PI / 4 - turn, opacity, true);
                }
            }
            for (int i = 0; i < wisps; i++) {
                double seed = (i * .618034 + phase) % 1;
                double travel = (life - seed * .18) / (1 - seed * .18);
                if (travel <= 0) continue;
                double a = phase + i * 2.39996 + travel * (1.4 + seed);
                double spread = r * (.78 + seed * .23 - travel * .38);
                double px = x + Math.cos(a) * spread, pz = z + Math.sin(a) * spread;
                double py = y + radius * (.07 + travel * (1.1 + seed * 1.55));
                double size = (.07 + .078 * radius) * Math.sin(Math.PI * Math.sqrt(travel));
                IIcon icon = switch (element) {
                    case FIRE -> ReadySpellParticles
                        .flameIcon(i, (int) (travel * ReadySpellParticles.flameFrameCount()));
                    case ICE -> ReadySpellParticles.snowIcon(i);
                    case EARTH -> ReadySpellParticles.leafIcon(i);
                    case LIGHTNING -> MagicMissileEffects.lightningIcon(i, (int) (age * .65 + i) % 4);
                    case NECROMANCY -> smoke;
                    default -> ReadySpellParticles
                        .sparkleIcon((int) (travel * ReadySpellParticles.sparkleFrameCount()));
                };
                if (icon == null) continue;
                if (element == SpellElement.FIRE) {
                    size *= 1.65;
                    t.setColorRGBA_F(1, .86F, .58F, alpha);
                } else if (element == SpellElement.NECROMANCY) {
                    size *= 1.35;
                    t.setColorRGBA_F(colour[0], colour[1], colour[2], alpha * .7F);
                } else t.setColorRGBA_F(glow[0], glow[1], glow[2], alpha);
                for (int corner = 0; corner < 4; corner++) {
                    double side = corner < 2 ? -size : size, up = (corner == 0 || corner == 3) ? -size : size;
                    t.addVertexWithUV(
                        px + rx * side + rxy * up,
                        py + rz * up,
                        pz + ryz * side + rxz * up,
                        side < 0 ? icon.getMaxU() : icon.getMinU(),
                        up < 0 ? icon.getMaxV() : icon.getMinV());
                }
            }
        }

        /** Tapered arcs with a softer wash running inward. Sample a single pale texel from the block atlas. */
        private void band(Tessellator t, double x, double y, double z, double r, double turn, float alpha,
            boolean inner) {
            IIcon white = Blocks.snow.getIcon(1, 0);
            double u = white.getInterpolatedU(8), v = white.getInterpolatedV(8);
            int arcs = inner ? 1 : 4;
            int steps = inner ? 4 : radius > 1 ? 12 : 6;
            // A flying summon can put the viewer below the seal.
            double sweep = (y > 0 ? -1 : 1) * (inner ? 2 * Math.PI : 6.13) / arcs;
            for (int arc = 0; arc < arcs; arc++) {
                double start = turn + arc * Math.PI * 2 / arcs;
                double dx = Math.cos(start), dz = Math.sin(start);
                for (int i = 1; i <= steps; i++) {
                    double f = (double) i / steps;
                    double angle = start + f * sweep;
                    double nx = Math.cos(angle), nz = Math.sin(angle);
                    double edge = r - (inner ? .023 * r : (.022 + .019 * r) * (.6 + .4 * f));
                    t.setColorRGBA_F(glow[0], glow[1], glow[2], inner ? alpha * .72F : alpha);
                    t.addVertexWithUV(x + dx * r, y, z + dz * r, u, v);
                    t.addVertexWithUV(x + dx * edge, y, z + dz * edge, u, v);
                    t.addVertexWithUV(x + nx * edge, y, z + nz * edge, u, v);
                    t.addVertexWithUV(x + nx * r, y, z + nz * r, u, v);
                    t.setColorRGBA_F(colour[0], colour[1], colour[2], alpha * .43F);
                    t.addVertexWithUV(x + nx * edge, y, z + nz * edge, u, v);
                    t.addVertexWithUV(x + dx * edge, y, z + dz * edge, u, v);
                    t.setColorRGBA_F(colour[0], colour[1], colour[2], 0);
                    t.addVertexWithUV(x + dx * r * .88, y, z + dz * r * .88, u, v);
                    t.addVertexWithUV(x + nx * r * .88, y, z + nz * r * .88, u, v);
                    dx = nx;
                    dz = nz;
                }
            }
        }
    }

    private SummonEffects() {}
}
