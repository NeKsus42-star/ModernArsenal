package com.modernarsenal;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = Arsenal.ID, name = "Modern Arsenal", version = "1.1.0",
     acceptedMinecraftVersions = "[1.12.2]", dependencies = "required-after:forge@[14.23.5.2860,)")
@Mod.EventBusSubscriber(modid = Arsenal.ID)
public final class Arsenal {
    public static final String ID = "modernarsenal";
    private static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel(ID);
    @SidedProxy(clientSide = "com.modernarsenal.Client", serverSide = "com.modernarsenal.Common")
    public static Common proxy;

    static final SoundEvent RELOAD = sound("reload");
    static final SoundEvent CLICK = sound("dry");
    static final SoundEvent SPARK = sound("spark");
    static final SoundEvent LUMEN = sound("lumen");
    static final SoundEvent STORM = sound("storm");

    static final Item CELLS = item("light_cell", new Item());
    static final Item COILS = item("pulse_cell", new Item());
    static final Gun SIDEARM = item("spark_sidearm", new Gun(CELLS, SPARK, 8, 8, 22, 30, 5, 1, 2.4f, .8f));
    static final Gun CARBINE = item("lumen_carbine", new Gun(COILS, LUMEN, 16, 5, 32, 46, 6, 1, 1.8f, .62f));
    static final Gun SCATTER = item("storm_scatter", new Gun(COILS, STORM, 5, 18, 38, 22, 9, 5, 5.8f, .76f));
    static final Item PINK_APPLE = item("pink_apple", new PinkApple()).setCreativeTab(net.minecraft.creativetab.CreativeTabs.FOOD);
    static final Item[] ITEMS = {CELLS, COILS, SIDEARM, CARBINE, SCATTER, PINK_APPLE};

    public static ResourceLocation id(String path) { return new ResourceLocation(ID, path); }

    private static <T extends Item> T item(String path, T item) {
        item.setRegistryName(id(path));
        item.setUnlocalizedName(ID + "." + path);
        item.setCreativeTab(net.minecraft.creativetab.CreativeTabs.COMBAT);
        return item;
    }

    private static SoundEvent sound(String path) { return new SoundEvent(id(path)).setRegistryName(id(path)); }

    @SubscribeEvent public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(ITEMS);
    }
    @SubscribeEvent public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().registerAll(RELOAD, CLICK, SPARK, LUMEN, STORM);
    }
    @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) {
        NET.registerMessage(ReloadHandler.class, Reload.class, 0, Side.SERVER);
        NET.registerMessage(KickHandler.class, Kick.class, 1, Side.CLIENT);
        proxy.setup();
    }

    static void sendReload() { NET.sendToServer(new Reload()); }
    static void sendKick(EntityPlayerMP player, float kick) { NET.sendTo(new Kick(kick), player); }

    public static final class Reload implements IMessage {
        public Reload() {}
        public void fromBytes(ByteBuf b) {}
        public void toBytes(ByteBuf b) {}
    }
    public static final class Kick implements IMessage {
        private float power;
        public Kick() {}
        Kick(float power) { this.power = power; }
        public void fromBytes(ByteBuf b) { power = b.readFloat(); }
        public void toBytes(ByteBuf b) { b.writeFloat(power); }
    }
    public static final class ReloadHandler implements IMessageHandler<Reload, IMessage> {
        public IMessage onMessage(Reload msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!player.isEntityAlive() || player.isSpectator()) return;
                ItemStack stack = player.getItemStackFromSlot(EntityEquipmentSlot.MAINHAND);
                if (stack.getItem() instanceof Gun) ((Gun) stack.getItem()).startReload(stack, player);
            });
            return null;
        }
    }
    public static final class KickHandler implements IMessageHandler<Kick, IMessage> {
        public IMessage onMessage(Kick msg, MessageContext ctx) {
            proxy.kick(msg.power);
            return null;
        }
    }
}
