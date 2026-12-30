package com.bending.content;

import com.bending.BendingData;
import com.bending.Network;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ScrollItem extends Item {
    public ScrollItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            BendingData data = BendingData.get(sp);
            // si ya tiene una eleccion pendiente no se gasta otro pergamino
            if (data.element() != null && !data.canChoose()) {
                data.setChoose(true);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            Network.sync(sp, true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
