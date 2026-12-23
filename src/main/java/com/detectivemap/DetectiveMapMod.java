package com.detectivemap;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(DetectiveMapMod.MODID)
public class DetectiveMapMod {
    public static final String MODID = "detectivemap";

    public DetectiveMapMod() {
        MinecraftForge.EVENT_BUS.addListener(this::onCommands);
    }

    private void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("builddetective")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    if (!sp.isCreative()) {
                        ctx.getSource().sendFailure(Component.literal("Перейди в Креатив!"));
                        return 0;
                    }
                    ServerLevel sl = sp.serverLevel();
                    BlockPos origin = sp.blockPosition().offset(2, 0, 2);
                    DistrictBuilder.build(sl, origin, sp);
                    return 1;
                }));
    }
}
