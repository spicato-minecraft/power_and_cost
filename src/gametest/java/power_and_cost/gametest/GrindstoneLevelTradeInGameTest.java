package power_and_cost.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/**
 * Grindstone disenchant pays whole levels from non-curse enchantment power and spawns no orbs.
 */
public class GrindstoneLevelTradeInGameTest {

    @GameTest(maxTicks = 200)
    public void knockbackBookPaysOneLevel(GameTestHelper context) {
        Session session = open(context);
        session.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(
                AnvilGameTestHelper.enchantedBook(context, Enchantments.KNOCKBACK, 1)
        );
        takeResult(context, session, 1);
        ItemStack result = session.menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem();
        if (!result.is(Items.BOOK)) {
            throw AnvilGameTestHelper.fail("Expected a plain book, got " + result);
        }
        context.succeed();
    }

    @GameTest(maxTicks = 200)
    public void bookAndGearWithTheSameEnchantPayTheSameLevels(GameTestHelper context) {
        Session book = open(context);
        book.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(
                AnvilGameTestHelper.enchantedBook(context, Enchantments.SHARPNESS, 5)
        );
        takeResult(context, book, 5);

        Session sword = open(context);
        ItemStack diamond = new ItemStack(Items.DIAMOND_SWORD);
        AnvilGameTestHelper.enchant(context, diamond, Enchantments.SHARPNESS, 5);
        sword.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(diamond);
        takeResult(context, sword, 5);
        context.succeed();
    }

    @GameTest(maxTicks = 200)
    public void curseOnlyPaysNothingAndKeepsTheCurse(GameTestHelper context) {
        Session session = open(context);
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        AnvilGameTestHelper.enchant(context, helmet, Enchantments.BINDING_CURSE, 1);
        session.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(helmet);
        session.player.experienceProgress = 0.4F;
        takeResult(context, session, 0);
        if (session.player.experienceProgress != 0.4F) {
            throw AnvilGameTestHelper.fail("Curse grind changed experience progress to " + session.player.experienceProgress);
        }
        ItemStack result = session.menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem();
        int curse = EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(
                context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.BINDING_CURSE)
        );
        if (curse != 1) {
            throw AnvilGameTestHelper.fail("Expected Binding Curse to remain, level " + curse);
        }
        context.succeed();
    }

    @GameTest(maxTicks = 200)
    public void bothSlotsAreSummedThenCurvedOnce(GameTestHelper context) {
        Session session = open(context);
        ItemStack sharp = new ItemStack(Items.IRON_SWORD);
        AnvilGameTestHelper.enchant(context, sharp, Enchantments.SHARPNESS, 5);
        ItemStack durable = new ItemStack(Items.IRON_SWORD);
        AnvilGameTestHelper.enchant(context, durable, Enchantments.UNBREAKING, 3);
        session.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(sharp);
        session.menu.getSlot(GrindstoneMenu.ADDITIONAL_SLOT).set(durable);
        // 70 + 24 = 94. One curve is 6. Adding each slot's levels would be 5 + 2.
        takeResult(context, session, 6);
        context.succeed();
    }

    @GameTest(maxTicks = 200)
    public void stackedBookProducesNoResultAndNoLevels(GameTestHelper context) {
        Session session = open(context);
        ItemStack books = AnvilGameTestHelper.enchantedBook(context, Enchantments.SHARPNESS, 5);
        books.setCount(4);
        session.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(books);
        if (!session.menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem().isEmpty()) {
            throw AnvilGameTestHelper.fail("A stack of books should not produce a grindstone result");
        }
        if (session.player.experienceLevel != 0) {
            throw AnvilGameTestHelper.fail("Stack setup changed levels to " + session.player.experienceLevel);
        }
        context.succeed();
    }

    @GameTest(maxTicks = 200)
    public void unenchantedGearPaysNothing(GameTestHelper context) {
        Session session = open(context);
        session.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(new ItemStack(Items.IRON_SWORD));
        if (!session.menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem().isEmpty()) {
            throw AnvilGameTestHelper.fail("An unenchanted sword should not produce a grindstone result");
        }
        context.succeed();
    }

    @GameTest(maxTicks = 200)
    public void partialProgressIsKept(GameTestHelper context) {
        Session session = open(context);
        session.player.experienceProgress = 0.4F;
        session.menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(
                AnvilGameTestHelper.enchantedBook(context, Enchantments.MENDING, 1)
        );
        takeResult(context, session, 5);
        if (session.player.experienceProgress != 0.4F) {
            throw AnvilGameTestHelper.fail("Expected progress 0.4 to remain, got " + session.player.experienceProgress);
        }
        context.succeed();
    }

    private static void takeResult(GameTestHelper context, Session session, int expectedLevels) {
        ServerLevel level = context.getLevel();
        int orbsBefore = orbsNear(level, session.pos);
        ItemStack result = session.menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem();
        if (result.isEmpty()) {
            throw AnvilGameTestHelper.fail("Expected a grindstone result to take");
        }
        session.menu.getSlot(GrindstoneMenu.RESULT_SLOT).onTake(session.player, result.copy());
        if (session.player.experienceLevel != expectedLevels) {
            throw AnvilGameTestHelper.fail(
                    "Expected " + expectedLevels + " levels, got " + session.player.experienceLevel
            );
        }
        int orbsAfter = orbsNear(level, session.pos);
        if (orbsAfter != orbsBefore) {
            throw AnvilGameTestHelper.fail(
                    "Grindstone spawned experience orbs (" + orbsBefore + " -> " + orbsAfter + ")"
            );
        }
    }

    private static int orbsNear(ServerLevel level, BlockPos pos) {
        return level.getEntities(
                EntityTypeTest.forClass(ExperienceOrb.class),
                new AABB(pos).inflate(2.0),
                orb -> true
        ).size();
    }

    private static Session open(GameTestHelper context) {
        AnvilGameTestHelper.buildFloor(context, 3);
        BlockPos pos = context.absolutePos(new BlockPos(1, 1, 1));
        context.setBlock(pos, Blocks.GRINDSTONE.defaultBlockState());
        ServerLevel level = context.getLevel();
        ServerPlayer player = new ServerPlayer(
                level.getServer(),
                level,
                new GameProfile(UUID.randomUUID(), "GrindstoneTest"),
                ClientInformation.createDefault()
        );
        player.getAbilities().instabuild = false;
        player.experienceLevel = 0;
        player.experienceProgress = 0.0F;
        GrindstoneMenu menu = new GrindstoneMenu(0, player.getInventory(), ContainerLevelAccess.create(level, pos));
        return new Session(menu, player, pos);
    }

    private record Session(GrindstoneMenu menu, ServerPlayer player, BlockPos pos) {
    }
}
