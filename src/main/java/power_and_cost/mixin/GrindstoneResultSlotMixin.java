package power_and_cost.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import power_and_cost.PowerAndCost;
import power_and_cost.power.GrindstoneLevelPayout;

/**
 * Replaces the grindstone experience-orb payout with whole levels.
 * The result slot is the anonymous class that calls {@code ExperienceOrb.award}.
 */
@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public class GrindstoneResultSlotMixin {

    @Shadow(remap = false)
    @Final
    private GrindstoneMenu this$0;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void power_and_cost$grantLevels(Player player, ItemStack carried, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        Container inputs = ((GrindstoneMenuAccess) this.this$0).getRepairSlots();
        int levels = GrindstoneLevelPayout.levelsForInputs(
                inputs.getItem(0),
                inputs.getItem(1),
                PowerAndCost.POWER_LEVEL_CALCULATOR
        );
        if (levels > 0) {
            player.giveExperienceLevels(levels);
        }
    }

    @Redirect(
            method = "lambda$onTake$0",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"
            ),
            remap = false
    )
    private void power_and_cost$skipExperienceOrbs(ServerLevel level, Vec3 pos, int amount) {
    }
}
