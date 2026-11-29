package power_and_cost.power;

import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Levels paid when a grindstone removes enchantments.
 *
 * <p>Curve, applied only when {@code power > 0}:
 * {@code max(1, 1 + 0.69 × √power − 2)}, round half away from zero, then cap at 10.
 * {@code power <= 0} pays 0 so a grind with no non-curse enchantments matches vanilla's
 * zero experience-orb payout.
 */
public final class GrindstoneLevelPayout {

    /** Levels per square root of enchantment power. */
    public static final double GAIN = 0.69;

    /** Minimum levels when enchantment power is positive. */
    public static final int FLOOR_LEVELS = 1;

    /** Maximum levels after rounding. */
    public static final int CAP_LEVELS = 10;

    private GrindstoneLevelPayout() {
    }

    /**
     * @param power live Power and Cost enchantment power, not levels and not material power
     * @return whole experience levels
     */
    public static int levelsFromEnchantmentPower(int power) {
        if (power <= 0) {
            return 0;
        }
        double raw = 1.0 + GAIN * Math.sqrt(power) - 2.0;
        double atLeastFloor = Math.max(FLOOR_LEVELS, raw);
        return Math.min(CAP_LEVELS, roundHalfAwayFromZero(atLeastFloor));
    }

    /**
     * One payout for both grindstone inputs. Power is the sum of non-curse enchantment
     * power. Stack count is ignored, matching vanilla {@code getExperienceFromItem}.
     */
    public static int levelsForInputs(ItemStack first, ItemStack second, PowerLevelCalculator calculator) {
        int power = nonCurseEnchantmentPower(first, calculator) + nonCurseEnchantmentPower(second, calculator);
        return levelsFromEnchantmentPower(power);
    }

    public static int nonCurseEnchantmentPower(ItemStack stack, PowerLevelCalculator calculator) {
        if (stack.isEmpty()) {
            return 0;
        }
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        int total = 0;
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.is(EnchantmentTags.CURSE)) {
                continue;
            }
            total += calculator.computeEnchantmentPower(holder, enchantments.getLevel(holder));
        }
        return total;
    }

    /**
     * Half away from zero. The grindstone curve only rounds values at or above 1,
     * where this matches {@link Math#round(double)}.
     */
    static int roundHalfAwayFromZero(double value) {
        double roundedMagnitude = Math.floor(Math.abs(value) + 0.5);
        return (int) Math.copySign(roundedMagnitude, value);
    }
}
