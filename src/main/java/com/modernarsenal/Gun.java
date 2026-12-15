package com.modernarsenal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

final class Gun extends Item {
    private static final String AMMO = "Rounds", RELOAD = "ReloadUntil", RATE = "ModernArsenalNextShot";
    private final Item ammo;
    private final SoundEvent sound;
    final int capacity;
    private final int delay, reloadTime, range, damage, pellets;
    private final float recoil;
    final float zoom;

    Gun(Item ammo, SoundEvent sound, int capacity, int delay, int reloadTime,
        int range, int damage, int pellets, float recoil, float zoom) {
        this.ammo = ammo; this.sound = sound; this.capacity = capacity;
        this.delay = delay; this.reloadTime = reloadTime; this.range = range;
        this.damage = damage; this.pellets = pellets; this.recoil = recoil; this.zoom = zoom;
        setMaxStackSize(1);
    }

    private static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return stack.getTagCompound();
    }
    int rounds(ItemStack stack) {
        return stack.hasTagCompound() ? MathHelper.clamp(stack.getTagCompound().getInteger(AMMO), 0, capacity) : 0;
    }
    boolean isReloading(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey(RELOAD);
    }
    private int ammoInInventory(EntityPlayer p) {
        int count = 0;
        for (ItemStack s : p.inventory.mainInventory) if (s.getItem() == ammo) count += s.getCount();
        return count;
    }
    private int takeAmmo(EntityPlayer p, int amount) {
        if (p.capabilities.isCreativeMode) return amount;
        int taken = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            if (taken == amount) break;
            if (s.getItem() != ammo) continue;
            int n = Math.min(amount - taken, s.getCount());
            s.shrink(n); taken += n;
        }
        p.inventory.markDirty();
        return taken;
    }
    void startReload(ItemStack stack, EntityPlayer p) {
        if (isReloading(stack) || rounds(stack) == capacity || p.getCooldownTracker().hasCooldown(this)) return;
        if (!p.capabilities.isCreativeMode && ammoInInventory(p) == 0) {
            p.sendStatusMessage(new TextComponentTranslation("modernarsenal.no_ammo"), true);
            return;
        }
        tag(stack).setLong(RELOAD, p.world.getTotalWorldTime() + reloadTime);
        play(p, Arsenal.RELOAD);
    }

    @Override public void onUpdate(ItemStack stack, World world, Entity holder, int slot, boolean selected) {
        if (world.isRemote || !isReloading(stack)) return;
        if (!(holder instanceof EntityPlayer) || ((EntityPlayer) holder).getHeldItemMainhand() != stack
                || !holder.isEntityAlive() || ((EntityPlayer) holder).isSpectator()) {
            tag(stack).removeTag(RELOAD); return;
        }
        if (world.getTotalWorldTime() >= tag(stack).getLong(RELOAD)) {
            tag(stack).removeTag(RELOAD);
            int before = rounds(stack);
            tag(stack).setInteger(AMMO, before + takeAmmo((EntityPlayer) holder, capacity - before));
        }
    }
    @Override public boolean onDroppedByPlayer(ItemStack stack, EntityPlayer player) {
        if (!player.world.isRemote && isReloading(stack)) tag(stack).removeTag(RELOAD);
        return true;
    }

    @Override public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack stack = p.getHeldItem(hand);
        if (hand != EnumHand.MAIN_HAND || p.isSpectator()) return new ActionResult<>(EnumActionResult.PASS, stack);
        if (!w.isRemote && !isReloading(stack) && !p.getCooldownTracker().hasCooldown(this)) {
            long now = w.getTotalWorldTime();
            long next = p.getEntityData().getLong(RATE);
            if (next <= now || next - now > 40) {
                int count = rounds(stack);
                if (count == 0) {
                    p.getCooldownTracker().setCooldown(this, 5);
                    play(p, Arsenal.CLICK);
                } else {
                    p.getEntityData().setLong(RATE, now + delay);
                    tag(stack).setInteger(AMMO, count - 1);
                    p.getCooldownTracker().setCooldown(this, delay);
                    play(p, sound);
                    fire(w, p);
                    if (p instanceof EntityPlayerMP) Arsenal.sendKick((EntityPlayerMP) p, recoil * (p.isSneaking() ? .62f : 1f));
                }
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private static void play(EntityPlayer p, SoundEvent sound) {
        p.world.playSound(null, p.posX, p.posY, p.posZ, sound, SoundCategory.PLAYERS, .85f, 1f);
    }

    private void fire(World world, EntityPlayer player) {
        Vec3d origin = player.getPositionEyes(1f), look = player.getLook(1f);
        double spread = (pellets > 1 ? .105 : .027) * (player.isSneaking() ? .49 : 1);
        List<EntityLivingBase> hits = new ArrayList<>();
        for (int i = 0; i < pellets; i++) {
            Vec3d direction = look.addVector((world.rand.nextDouble() - .5) * spread,
                    (world.rand.nextDouble() - .5) * spread, (world.rand.nextDouble() - .5) * spread).normalize();
            Vec3d end = origin.add(direction.scale(range));
            RayTraceResult block = world.rayTraceBlocks(origin, end, false, true, false);
            if (block != null) end = block.hitVec;
            AxisAlignedBB box = new AxisAlignedBB(origin.x, origin.y, origin.z, end.x, end.y, end.z).grow(1);
            EntityLivingBase closest = null;
            double distance = origin.squareDistanceTo(end);
            for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                if (e == player || !e.isEntityAlive() || !e.canBeCollidedWith()) continue;
                AxisAlignedBB bounds = e.getEntityBoundingBox();
                RayTraceResult hit = bounds.calculateIntercept(origin, end);
                double d = bounds.contains(origin) ? 0 : hit == null ? Double.MAX_VALUE : origin.squareDistanceTo(hit.hitVec);
                if (d < distance) { distance = d; closest = e; }
            }
            if (closest != null) hits.add(closest);
        }
        // One damage event per victim; no changes to vanilla invulnerability timers.
        for (EntityLivingBase e : new java.util.LinkedHashSet<>(hits)) {
            if (e instanceof EntityPlayer && !player.canAttackPlayer((EntityPlayer) e)) continue;
            int n = java.util.Collections.frequency(hits, e);
            e.attackEntityFrom(DamageSource.causePlayerDamage(player).setProjectile(), pellets == 1 ? damage
                    : Math.min(damage, 2.5f * n));
        }
    }
}
