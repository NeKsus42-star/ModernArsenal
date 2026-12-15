package com.modernarsenal;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

final class PinkApple extends ItemFood {
    PinkApple() {
        super(6, 0.6F, false);
        setAlwaysEdible();
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) player.clearActivePotions();
    }
}
