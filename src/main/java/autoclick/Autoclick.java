package autoclick;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class Autoclick implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, environment) ->
            dispatcher.register(literal("autoclick")
                .requires(src -> src.hasPermission(2))
                .then(argument("item", ItemArgument.item(buildContext))
                    .then(argument("from", BlockPosArgument.blockPos())
                        .then(argument("to", BlockPosArgument.blockPos())
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                ItemInput input = ItemArgument.getItem(ctx, "item");
                                BlockPos from = BlockPosArgument.getBlockPos(ctx, "from");
                                BlockPos to = BlockPosArgument.getBlockPos(ctx, "to");

                                ItemStack previous = player.getItemInHand(InteractionHand.MAIN_HAND);
                                Level level = player.level();
                                int clicked = 0;
                                try {
                                    player.setItemInHand(InteractionHand.MAIN_HAND, input.createItemStack(1, false));
                                    for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                                        if (!level.hasChunkAt(pos) || level.getBlockState(pos).isAir()) continue;
                                        BlockPos target = pos.immutable();
                                        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
                                        InteractionResult result = player.gameMode.useItemOn(
                                            player, level, player.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND, hit);
                                        if (result.consumesAction()) clicked++;
                                    }
                                } finally {
                                    player.setItemInHand(InteractionHand.MAIN_HAND, previous);
                                }

                                int total = clicked;
                                ctx.getSource().sendSuccess(() -> Component.literal("Clicked: " + total), false);
                                return total;
                            }))))));
    }
}
