package me.sorihiko.dango.forge.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraftforge.client.ClientCommandHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "sendUnsignedCommand", at = @At("HEAD"), cancellable = true)
    private void dangomusic$runPartyCommand(String command, CallbackInfoReturnable<Boolean> callback) {
        if (command.startsWith("dangomusic join ") && ClientCommandHandler.runCommand(command)) {
            callback.setReturnValue(true);
        }
    }
}
