package dev.soberanos.client;

import dev.soberanos.Hero;
import dev.soberanos.Soberanos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import java.util.EnumMap;
import java.util.Map;

/** Renderiza a skin do herói sem reentrar no evento de renderização do braço. */
public final class SkinRender {
    private static final Map<Hero, PlayerRenderer> RENDERERS = new EnumMap<>(Hero.class);
    private static boolean busy, disabled;

    private static final class HeroPlayerRenderer extends PlayerRenderer {
        private final ResourceLocation texture;
        HeroPlayerRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx, boolean slim, ResourceLocation texture) {
            super(ctx, slim);
            this.texture = texture;
        }
        @Override public ResourceLocation getTextureLocation(AbstractClientPlayer p) { return texture; }
    }

    @EventBusSubscriber(modid = Soberanos.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
            var ctx = e.getContext();
            RENDERERS.put(Hero.ASTRO, new HeroPlayerRenderer(ctx, true, Soberanos.id("textures/skin/astro.png")));
            RENDERERS.put(Hero.SOBERANO, new HeroPlayerRenderer(ctx, false, Soberanos.id("textures/skin/soberano.png")));
        }
    }

    static Hero skinOf(Player p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        if (p == mc.player) return ClientState.active ? ClientState.hero() : null;
        int[] s = ClientState.SKINS.get(p.getId());
        return s != null && s[1] > mc.level.getGameTime() ? Hero.of(s[0]) : null;
    }

    @EventBusSubscriber(modid = Soberanos.ID, value = Dist.CLIENT)
    public static final class Game {
        @SubscribeEvent static void pre(RenderPlayerEvent.Pre e) {
            if (busy || disabled || !(e.getEntity() instanceof AbstractClientPlayer pl)) return;
            Hero h = skinOf(pl);
            PlayerRenderer r = h == null ? null : RENDERERS.get(h);
            if (r == null) return;
            e.setCanceled(true);
            busy = true;
            try {
                r.render(pl, pl.getYRot(), e.getPartialTick(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight());
            } catch (Throwable t) {
                disabled = true;
                System.err.println("[soberanos] skins desativadas por erro: " + t);
            } finally {
                busy = false;
            }
        }
        // RenderArmEvent foi removido: chamar renderRightHand/renderLeftHand daqui
        // dispara o mesmo evento novamente e causa StackOverflowError ao pressionar V.
    }
    private SkinRender() {}
}