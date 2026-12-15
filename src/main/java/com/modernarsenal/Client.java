package com.modernarsenal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;

public final class Client extends Common {
    private final KeyBinding reload = new KeyBinding("modernarsenal.key.reload", Keyboard.KEY_R, "modernarsenal.keys");

    @Override public void setup() {
        ClientRegistry.registerKeyBinding(reload);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Mod.EventBusSubscriber(modid = Arsenal.ID, value = Side.CLIENT)
    public static final class Models {
        @SubscribeEvent public static void register(ModelRegistryEvent event) {
            for (Item item : Arsenal.ITEMS) if (item != Arsenal.PINK_APPLE) ModelLoader.setCustomModelResourceLocation(item, 0,
                    new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
    }

    @SubscribeEvent public void onKey(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        while (reload.isPressed()) {
            if (mc.currentScreen == null && mc.player != null && !mc.player.isSpectator()
                    && mc.player.getHeldItemMainhand().getItem() instanceof Gun) Arsenal.sendReload();
        }
    }

    @Override public void kick(float power) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.player != null && mc.player.getHeldItemMainhand().getItem() instanceof Gun)
                mc.player.rotationPitch = MathHelper.clamp(mc.player.rotationPitch - power, -90f, 90f);
        });
    }

    @SubscribeEvent public void onFov(FOVUpdateEvent event) {
        ItemStack stack = event.getEntity().getHeldItemMainhand();
        if (event.getEntity().isSneaking() && !event.getEntity().isSpectator() && stack.getItem() instanceof Gun)
            event.setNewfov(event.getNewfov() * ((Gun) stack.getItem()).zoom);
    }

    @SubscribeEvent public void onHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.gameSettings.hideGUI || mc.player.isSpectator()) return;
        ItemStack stack = mc.player.getHeldItemMainhand();
        if (!(stack.getItem() instanceof Gun)) return;
        Gun gun = (Gun) stack.getItem();
        String label = gun.isReloading(stack) ? I18n.format("modernarsenal.reloading") : gun.rounds(stack) + " / " + gun.capacity;
        int x = event.getResolution().getScaledWidth() - mc.fontRenderer.getStringWidth(label) - 9;
        mc.fontRenderer.drawStringWithShadow(label, x, event.getResolution().getScaledHeight() - 23,
                gun.rounds(stack) == 0 ? 0xFFBD74 : 0xB9F5F5);
    }
}
