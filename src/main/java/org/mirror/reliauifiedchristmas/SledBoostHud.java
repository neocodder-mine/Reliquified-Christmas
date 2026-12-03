package org.mirror.reliauifiedchristmas;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID, value = Dist.CLIENT)
public final class SledBoostHud {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(
            ReliauifiedChristmas.MOD_ID, "sled_snow_charge");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ReliauifiedChristmas.MOD_ID, "textures/gui/sled_snow_charge.png");
    private static final int WIDTH = 100;
    private static final int HEIGHT = 12;
    private static final int FILL_WIDTH = 82;
    private static final int FILL_X = 15;
    private static final int TEXTURE_HEIGHT = 18;

    private static SledControlInput lastInput;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        var sled = riddenSled(minecraft);
        if (sled == null) {
            lastInput = null;
            return;
        }

        boolean controlsActive = minecraft.screen == null && !minecraft.isPaused();
        boolean boost = controlsActive && minecraft.options.keySprint.isDown() && minecraft.options.keyUp.isDown();
        boolean ascend = controlsActive && minecraft.options.keyJump.isDown();
        var input = new SledControlInput(sled.getId(), boost, ascend);
        if (!input.equals(lastInput)) {
            PacketDistributor.sendToServer(input);
            lastInput = input;
        }
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER, SledBoostHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        var minecraft = Minecraft.getInstance();
        var sled = riddenSled(minecraft);
        if (minecraft.options.hideGui || sled == null || sled.getSnowCapacity() <= 0) {
            return;
        }

        int x = 8;
        int y = graphics.guiHeight() - HEIGHT - 8;
        if (x + WIDTH + 4 > graphics.guiWidth() / 2 - 91) {
            y -= 42;
        }
        float charge = sled.getSnowCharge();
        float capacity = sled.getSnowCapacity();
        int fill = Mth.ceil(FILL_WIDTH * Mth.clamp(charge / capacity, 0, 1));
        graphics.blit(TEXTURE, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, TEXTURE_HEIGHT);
        if (fill > 0) {
            graphics.blit(TEXTURE, x + FILL_X, y + 3, FILL_X, HEIGHT, fill, 6, WIDTH, TEXTURE_HEIGHT);
        }
        String amount = Math.round(charge) + " / " + Math.round(capacity);
        graphics.drawString(minecraft.font, amount, x + FILL_X, y - 10, 0xD6F4FF, true);
    }

    private static FestiveSledEntity riddenSled(Minecraft minecraft) {
        var player = minecraft.player;
        if (player != null && !player.isSpectator() && player.getVehicle() instanceof FestiveSledEntity sled
                && sled.getControllingPassenger() == player) {
            return sled;
        }
        return null;
    }
}
