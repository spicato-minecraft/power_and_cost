package power_and_cost.power;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GrindstoneLevelPayoutTest {

    @Test
    void nonPositivePowerPaysNothing() {
        assertEquals(0, GrindstoneLevelPayout.levelsFromEnchantmentPower(0));
        assertEquals(0, GrindstoneLevelPayout.levelsFromEnchantmentPower(-1));
    }

    @Test
    void floorHoldsUntilTheCurveReachesOne() {
        assertEquals(1, GrindstoneLevelPayout.levelsFromEnchantmentPower(1));
        assertEquals(1, GrindstoneLevelPayout.levelsFromEnchantmentPower(4));
        assertEquals(1, GrindstoneLevelPayout.levelsFromEnchantmentPower(8));
        assertEquals(1, GrindstoneLevelPayout.levelsFromEnchantmentPower(9));
        assertEquals(1, GrindstoneLevelPayout.levelsFromEnchantmentPower(12));
    }

    @Test
    void knownEnchantmentPowers() {
        assertEquals(2, GrindstoneLevelPayout.levelsFromEnchantmentPower(16));
        assertEquals(2, GrindstoneLevelPayout.levelsFromEnchantmentPower(24));
        assertEquals(5, GrindstoneLevelPayout.levelsFromEnchantmentPower(70));
        assertEquals(6, GrindstoneLevelPayout.levelsFromEnchantmentPower(94));
        assertEquals(7, GrindstoneLevelPayout.levelsFromEnchantmentPower(124));
        assertEquals(9, GrindstoneLevelPayout.levelsFromEnchantmentPower(210));
    }

    @Test
    void capAppliesAfterRounding() {
        assertEquals(9, GrindstoneLevelPayout.levelsFromEnchantmentPower(231));
        assertEquals(10, GrindstoneLevelPayout.levelsFromEnchantmentPower(232));
        assertEquals(10, GrindstoneLevelPayout.levelsFromEnchantmentPower(1000));
    }

    @Test
    void roundsHalfAwayFromZero() {
        assertEquals(3, GrindstoneLevelPayout.roundHalfAwayFromZero(2.5));
        assertEquals(2, GrindstoneLevelPayout.roundHalfAwayFromZero(1.5));
        assertEquals(-2, GrindstoneLevelPayout.roundHalfAwayFromZero(-1.5));
        assertEquals(-3, GrindstoneLevelPayout.roundHalfAwayFromZero(-2.5));
    }
}
