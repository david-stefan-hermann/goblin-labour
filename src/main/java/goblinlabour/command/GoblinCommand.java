package goblinlabour.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import goblinlabour.GoblinLabour;
import goblinlabour.GoblinNames;
import goblinlabour.block.GoblinBedBlockEntity;
import goblinlabour.entity.GoblinEntity;
import goblinlabour.item.GoblinData;
import goblinlabour.job.Assignment;
import goblinlabour.job.Job;
import goblinlabour.job.JobConfig;
import goblinlabour.ring.RingBooks;
import goblinlabour.ring.RingContainer;
import goblinlabour.ring.RingCrew;
import goblinlabour.ring.RingInventory;
import goblinlabour.staff.StaffSelection;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permission.HasCommandLevel;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.UUID;

/**
 * /goblinlabour spawn <bed> [name]                          spawns a fresh goblin on the bed (no blank needed)
 * /goblinlabour status <bed>                                bed status and the goblin's inventory
 * /goblinlabour job <bed> <rest|chop|farm|collect> [radius] sets a bed job
 * /goblinlabour replant <bed> <true|false>                  lumberjack replanting on or off
 * /goblinlabour dig <bed> <down|up> <origin> <width> <targetY> <stairs>   staff order without a staff
 * /goblinlabour tunnel <bed> <origin> <north|south|east|west> <width> <height> <length>
 * /goblinlabour tool <bed> <slot> <item>                    puts an item into the goblin's slot 0-17
 * /goblinlabour fillstorage <bed> <item>                    fills the storage row(s) with full stacks
 * /goblinlabour lid <chest> <true|false>                    opens or closes a chest lid (screenshots)
 * /goblinlabour ring start|move <pos> <yaw>                 a stand-in player with a Goblin Ring at pos (start calls its crew)
 * /goblinlabour ring toggle|status                          right-click of the stand-in's ring, crew and ring state
 * /goblinlabour ring give <item> <count>                    puts items into the stand-in's ring
 * /goblinlabour ring expire <seconds>                       sets the crew's time left
 * Operator level 2. Used by the RCON test scripts.
 */
public final class GoblinCommand {
    private GoblinCommand() {
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher, registryAccess));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("goblinlabour")
                .requires(source -> source.permissions().hasPermission(new HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                .then(Commands.literal("spawn")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .executes(ctx -> spawn(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"), null))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(ctx -> spawn(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                StringArgumentType.getString(ctx, "name"))))))
                .then(Commands.literal("columns")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.argument("target", BlockPosArgument.blockPos())
                                        .executes(ctx -> columns(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                BlockPosArgument.getLoadedBlockPos(ctx, "target"))))))
                .then(Commands.literal("status")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .executes(ctx -> status(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed")))))
                .then(Commands.literal("job")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.argument("job", StringArgumentType.word())
                                        .executes(ctx -> job(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                StringArgumentType.getString(ctx, "job"), -1))
                                        .then(Commands.argument("radius", IntegerArgumentType.integer(4, 64))
                                                .executes(ctx -> job(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                        StringArgumentType.getString(ctx, "job"), IntegerArgumentType.getInteger(ctx, "radius")))))))
                .then(Commands.literal("place")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("item", ItemArgument.item(context))
                                        .then(Commands.argument("yaw", FloatArgumentType.floatArg(-180.0f, 360.0f))
                                                .executes(ctx -> place(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"),
                                                        ItemArgument.getItem(ctx, "item").createItemStack(1), FloatArgumentType.getFloat(ctx, "yaw")))))))
                .then(Commands.literal("churn")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> churn(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"), -1))
                                .then(Commands.literal("placedrop")
                                        .executes(ctx -> churnPlaceDrop(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"), 0.0f))
                                        .then(Commands.argument("yaw", FloatArgumentType.floatArg(-180.0f, 360.0f))
                                                .executes(ctx -> churnPlaceDrop(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"),
                                                        FloatArgumentType.getFloat(ctx, "yaw")))))
                                .then(Commands.argument("milk", IntegerArgumentType.integer(0, goblinlabour.block.MilkChurnBlockEntity.CAPACITY))
                                        .executes(ctx -> churn(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"),
                                                IntegerArgumentType.getInteger(ctx, "milk"))))))
                .then(Commands.literal("chest")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.literal("clear")
                                        .executes(ctx -> chest(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"), null)))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> chest(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                BlockPosArgument.getLoadedBlockPos(ctx, "pos"))))))
                .then(Commands.literal("replant")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.argument("on", BoolArgumentType.bool())
                                        .executes(ctx -> replant(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                BoolArgumentType.getBool(ctx, "on"))))))
                .then(Commands.literal("dig")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.argument("kind", StringArgumentType.word())
                                        .then(Commands.argument("origin", BlockPosArgument.blockPos())
                                                .then(Commands.argument("width", IntegerArgumentType.integer(1, 5))
                                                        .then(Commands.argument("targetY", IntegerArgumentType.integer(-64, 320))
                                                                .then(Commands.argument("stairs", BoolArgumentType.bool())
                                                                        .executes(ctx -> dig(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                                                StringArgumentType.getString(ctx, "kind"),
                                                                                BlockPosArgument.getLoadedBlockPos(ctx, "origin"),
                                                                                IntegerArgumentType.getInteger(ctx, "width"),
                                                                                IntegerArgumentType.getInteger(ctx, "targetY"),
                                                                                BoolArgumentType.getBool(ctx, "stairs"))))))))))
                .then(Commands.literal("tunnel")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.argument("origin", BlockPosArgument.blockPos())
                                        .then(Commands.argument("direction", StringArgumentType.word())
                                                .then(Commands.argument("width", IntegerArgumentType.integer(1, 5))
                                                        .then(Commands.argument("height", IntegerArgumentType.integer(1, 5))
                                                                .then(Commands.argument("length", IntegerArgumentType.integer(4, 96))
                                                                        .executes(ctx -> tunnel(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                                                BlockPosArgument.getLoadedBlockPos(ctx, "origin"),
                                                                                StringArgumentType.getString(ctx, "direction"),
                                                                                IntegerArgumentType.getInteger(ctx, "width"),
                                                                                IntegerArgumentType.getInteger(ctx, "height"),
                                                                                IntegerArgumentType.getInteger(ctx, "length"))))))))))
                .then(Commands.literal("lid")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("open", BoolArgumentType.bool())
                                        .executes(ctx -> lid(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"),
                                                BoolArgumentType.getBool(ctx, "open"))))))
                .then(Commands.literal("ring")
                        .then(Commands.literal("start")
                                .then(Commands.argument("pos", Vec3Argument.vec3())
                                        .then(Commands.argument("yaw", FloatArgumentType.floatArg(-360.0f, 360.0f))
                                                .executes(ctx -> ringPlace(ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"),
                                                        FloatArgumentType.getFloat(ctx, "yaw"), true)))))
                        .then(Commands.literal("move")
                                .then(Commands.argument("pos", Vec3Argument.vec3())
                                        .then(Commands.argument("yaw", FloatArgumentType.floatArg(-360.0f, 360.0f))
                                                .executes(ctx -> ringPlace(ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"),
                                                        FloatArgumentType.getFloat(ctx, "yaw"), false)))))
                        .then(Commands.literal("toggle").executes(ctx -> ringToggle(ctx.getSource())))
                        .then(Commands.literal("status").executes(ctx -> ringStatus(ctx.getSource())))
                        .then(Commands.literal("select").executes(ctx -> ringSelect(ctx.getSource())))
                        .then(Commands.literal("deselect").executes(ctx -> ringDeselect(ctx.getSource())))
                        .then(Commands.literal("book")
                                .then(Commands.argument("enchantment", ResourceArgument.resource(context, Registries.ENCHANTMENT))
                                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 255))
                                                .executes(ctx -> ringBook(ctx.getSource(), ResourceArgument.getEnchantment(ctx, "enchantment"),
                                                        IntegerArgumentType.getInteger(ctx, "level"))))))
                        .then(Commands.literal("assist")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> ringAssist(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
                        .then(Commands.literal("tunnel")
                                .then(Commands.argument("origin", BlockPosArgument.blockPos())
                                        .then(Commands.argument("direction", StringArgumentType.word())
                                                .then(Commands.argument("width", IntegerArgumentType.integer(1, 5))
                                                        .then(Commands.argument("height", IntegerArgumentType.integer(1, 5))
                                                                .then(Commands.argument("length", IntegerArgumentType.integer(4, 96))
                                                                        .executes(ctx -> ringTunnel(ctx.getSource(),
                                                                                BlockPosArgument.getLoadedBlockPos(ctx, "origin"),
                                                                                StringArgumentType.getString(ctx, "direction"),
                                                                                IntegerArgumentType.getInteger(ctx, "width"),
                                                                                IntegerArgumentType.getInteger(ctx, "height"),
                                                                                IntegerArgumentType.getInteger(ctx, "length")))))))))
                        .then(Commands.literal("chest")
                                .then(Commands.literal("clear").executes(ctx -> ringChest(ctx.getSource(), null)))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> ringChest(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
                        .then(Commands.literal("digup")
                                .then(Commands.argument("origin", BlockPosArgument.blockPos())
                                        .then(Commands.argument("width", IntegerArgumentType.integer(1, 5))
                                                .then(Commands.argument("targetY", IntegerArgumentType.integer(-64, 320))
                                                        .executes(ctx -> ringDigUp(ctx.getSource(),
                                                                BlockPosArgument.getLoadedBlockPos(ctx, "origin"),
                                                                IntegerArgumentType.getInteger(ctx, "width"),
                                                                IntegerArgumentType.getInteger(ctx, "targetY")))))))
                        .then(Commands.literal("empty").executes(ctx -> ringEmpty(ctx.getSource())))
                        .then(Commands.literal("give")
                                .then(Commands.argument("item", ItemArgument.item(context))
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, RingInventory.SIZE * 64))
                                                .executes(ctx -> ringGive(ctx.getSource(), ItemArgument.getItem(ctx, "item").createItemStack(1),
                                                        IntegerArgumentType.getInteger(ctx, "count"))))))
                        .then(Commands.literal("drop")
                                .then(Commands.argument("item", ItemArgument.item(context))
                                        .executes(ctx -> ringDrop(ctx.getSource(), ItemArgument.getItem(ctx, "item").createItemStack(1)))))
                        .then(Commands.literal("expire")
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 3600))
                                        .executes(ctx -> ringExpire(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds"))))))
                .then(Commands.literal("dyecheck").executes(ctx -> dyeCheck(ctx.getSource())))
                .then(Commands.literal("tank")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> tank(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"), -1))
                                .then(Commands.argument("milk", IntegerArgumentType.integer(0, goblinlabour.block.MilkCanExpansionBlockEntity.CAPACITY))
                                        .executes(ctx -> tank(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"),
                                                IntegerArgumentType.getInteger(ctx, "milk"))))))
                .then(Commands.literal("pipe")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("side", StringArgumentType.word())
                                        .then(Commands.argument("mB", IntegerArgumentType.integer(-100_000, 100_000))
                                                .executes(ctx -> pipe(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos"),
                                                        StringArgumentType.getString(ctx, "side"), IntegerArgumentType.getInteger(ctx, "mB")))))))
                .then(Commands.literal("fillstorage")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.argument("item", ItemArgument.item(context))
                                        .executes(ctx -> fill(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                ItemArgument.getItem(ctx, "item").createItemStack(1))))))
                .then(Commands.literal("emptystorage")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .executes(ctx -> emptyStorage(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed")))))
                .then(Commands.literal("tool")
                        .then(Commands.argument("bed", BlockPosArgument.blockPos())
                                .then(Commands.argument("slot", IntegerArgumentType.integer(0, GoblinEntity.INVENTORY_SIZE - 1))
                                        .then(Commands.argument("item", ItemArgument.item(context))
                                                .executes(ctx -> tool(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "bed"),
                                                        IntegerArgumentType.getInteger(ctx, "slot"),
                                                        ItemArgument.getItem(ctx, "item").createItemStack(1))))))));
    }

    private static GoblinBedBlockEntity bed(CommandSourceStack source, BlockPos pos) {
        if (source.getLevel().getBlockEntity(pos) instanceof GoblinBedBlockEntity bed) return bed;
        source.sendFailure(Component.literal("No goblin bed at " + pos.toShortString()));
        return null;
    }

    private static int spawn(CommandSourceStack source, BlockPos pos, String name) {
        ServerLevel level = source.getLevel();
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        if (bed.findGoblin(level) != null) {
            source.sendFailure(Component.literal(bed.getGoblinName() + " already lives at " + pos.toShortString()));
            return 0;
        }
        String goblinName = name != null ? name : GoblinNames.random(level.getRandom());
        bed.spawnGoblin(level, GoblinData.fresh(goblinName));
        source.sendSuccess(() -> Component.literal("Spawned " + goblinName + " at " + pos.toShortString()), true);
        return 1;
    }

    /** Dev: why the bed's goblin can or cannot put a scaffold column next to a high block. */
    private static int columns(CommandSourceStack source, BlockPos bedPos, BlockPos target) {
        GoblinBedBlockEntity bed = bed(source, bedPos);
        if (bed == null) return 0;
        GoblinEntity goblin = bed.findGoblin(source.getLevel());
        if (goblin == null) {
            source.sendFailure(Component.literal("No goblin"));
            return 0;
        }
        String report = goblin.runner().columnReport(source.getLevel(), target);
        source.sendSuccess(() -> Component.literal(report), false);
        return 1;
    }

    private static int status(CommandSourceStack source, BlockPos pos) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        source.sendSuccess(bed::describe, false);
        GoblinEntity goblin = bed.findGoblin(source.getLevel());
        if (goblin != null) {
            StringBuilder sb = new StringBuilder("inventory:");
            for (int i = 0; i < GoblinEntity.INVENTORY_SIZE; i++) {
                ItemStack stack = goblin.getInventory().getItem(i);
                if (!stack.isEmpty()) sb.append(' ').append(i).append('=').append(stack.getCount()).append('x').append(stack.getItem());
            }
            sb.append(" | health=").append(goblin.getHealth()).append(" pos=").append(goblin.blockPosition().toShortString());
            sb.append(" onGround=").append(goblin.onGround()).append(" | ").append(goblin.runner().debug())
                    .append(" | ").append(goblin.restDebug()).append(" | ").append(goblin.goalDebug());
            if (bed.depositChest() != null) sb.append(" | chest=").append(bed.depositChest().toShortString());
            if (bed.getAssignment() != null) sb.append(" | order=").append(bed.getAssignment());
            source.sendSuccess(() -> Component.literal(sb.toString()), false);
        }
        return 1;
    }

    private static int job(CommandSourceStack source, BlockPos pos, String jobId, int radius) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        Job job = Job.byId(jobId);
        if (job.needsAssignment()) {
            source.sendFailure(Component.literal("Use /goblinlabour dig or tunnel for " + jobId));
            return 0;
        }
        JobConfig config = bed.getJob().withJob(job);
        if (radius > 0) config = config.withLength(radius);
        bed.setAssignment(null);
        bed.forgetJobBefore();
        bed.setJob(config);
        JobConfig set = config;
        source.sendSuccess(() -> Component.literal("Job at " + pos.toShortString() + ": " + set), true);
        return 1;
    }

    /** Dev: shows a Milk Churn's milk and slots, or sets its milk (mB) when {@code milk} is not negative. */
    private static int churn(CommandSourceStack source, BlockPos pos, int milk) {
        if (!(source.getLevel().getBlockEntity(pos) instanceof goblinlabour.block.MilkChurnBlockEntity churn)) {
            source.sendFailure(Component.literal("No Milk Churn at " + pos.toShortString()));
            return 0;
        }
        if (milk >= 0) churn.setMilk(milk);
        String slots = " input=" + stackText(churn.getItem(goblinlabour.block.MilkChurnBlockEntity.INPUT))
                + " output=" + stackText(churn.getItem(goblinlabour.block.MilkChurnBlockEntity.OUTPUT));
        source.sendSuccess(() -> Component.literal("Milk Churn at " + pos.toShortString() + ": milk=" + churn.getMilk()
                + " / " + goblinlabour.block.MilkChurnBlockEntity.CAPACITY + " mB" + slots), true);
        return 1;
    }

    /**
     * Dev: takes a Milk Churn item lying within two blocks of {@code pos} and places it at {@code pos} the way a player
     * would (setblock would not carry the item's milk over), then shows the churn.
     */
    /**
     * A stand-in player looking along {@code yaw} places the item at {@code pos} as if it clicked the top of the block
     * below: placement rules (a bed's foot end, a can's facing) run as they do in the game.
     */
    private static int place(CommandSourceStack source, BlockPos pos, ItemStack stack, float yaw) {
        ServerLevel level = source.getLevel();
        FakePlayer placer = FakePlayer.get(level);
        placer.setYRot(yaw);
        placer.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).subtract(0.0, 0.5, 0.0), Direction.UP, pos.below(), false);
        InteractionResult result = stack.useOn(new UseOnContext(placer, InteractionHand.MAIN_HAND, hit));
        placer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!result.consumesAction()) {
            source.sendFailure(Component.literal("Not placed at " + pos.toShortString() + ": " + result));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Placed " + level.getBlockState(pos)), false);
        return 1;
    }

    private static int churnPlaceDrop(CommandSourceStack source, BlockPos pos, float yaw) {
        ServerLevel level = source.getLevel();
        ItemEntity drop = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2.0),
                entity -> entity.getItem().is(GoblinLabour.MILK_CHURN_ITEM)).stream().findFirst().orElse(null);
        if (drop == null) {
            source.sendFailure(Component.literal("No Milk Churn item near " + pos.toShortString()));
            return 0;
        }
        FakePlayer placer = FakePlayer.get(level);
        placer.setYRot(yaw); // the can turns towards whoever places it
        ItemStack stack = drop.getItem().copyWithCount(1);
        placer.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).subtract(0.0, 0.5, 0.0), Direction.UP, pos.below(), false);
        InteractionResult result = stack.useOn(new UseOnContext(placer, InteractionHand.MAIN_HAND, hit));
        placer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!result.consumesAction()) {
            source.sendFailure(Component.literal("Could not place the Milk Churn at " + pos.toShortString() + ": " + result));
            return 0;
        }
        drop.getItem().shrink(1);
        if (drop.getItem().isEmpty()) drop.discard();
        return churn(source, pos, -1);
    }

    /** Dev: shows (and with {@code milk} sets) a Milk Can Expansion's tank. */
    private static int tank(CommandSourceStack source, BlockPos pos, int milk) {
        if (!(source.getLevel().getBlockEntity(pos) instanceof goblinlabour.block.MilkCanExpansionBlockEntity expansion)) {
            source.sendFailure(Component.literal("No Milk Can Expansion at " + pos.toShortString()));
            return 0;
        }
        if (milk >= 0) expansion.setMilk(milk);
        source.sendSuccess(() -> Component.literal("Milk Can Expansion at " + pos.toShortString() + ": milk=" + expansion.getMilk()
                + " / " + goblinlabour.block.MilkCanExpansionBlockEntity.CAPACITY + " mB (" + expansion.tank.amount + " droplets, "
                + expansion.tank.variant + ") signal=" + expansion.signal()), true);
        return 1;
    }

    /**
     * Dev: what a pipe or a Refined Storage importer does - finds the fluid storage at {@code pos} through Fabric's
     * {@code FluidStorage.SIDED} lookup from {@code side} and extracts (positive mB) or inserts (negative mB) milk in a
     * transaction.
     */
    private static int pipe(CommandSourceStack source, BlockPos pos, String side, int mB) {
        Direction direction = Direction.byName(side);
        if (direction == null) {
            source.sendFailure(Component.literal("Unknown side " + side));
            return 0;
        }
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> storage =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(source.getLevel(), pos, direction);
        if (storage == null) {
            source.sendFailure(Component.literal("No fluid storage at " + pos.toShortString() + " from " + side));
            return 0;
        }
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant milk =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(GoblinLabour.MILK_FLUID);
        long droplets = Math.abs(mB) * (net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET / 1000);
        long moved;
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                     net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            moved = mB >= 0 ? storage.extract(milk, droplets, transaction) : storage.insert(milk, droplets, transaction);
            transaction.commit();
        }
        long total = 0;
        for (net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> view : storage) {
            total += view.getAmount();
        }
        long left = total;
        String name = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes.getName(milk).getString();
        source.sendSuccess(() -> Component.literal("Pipe " + (mB >= 0 ? "extracted " : "inserted ") + moved / 81 + " mB of "
                + name + " from " + side + ", " + left / 81 + " mB left"), true);
        return 1;
    }

    /**
     * Dev: crafts every goblin chest colour with every dye (and the dye before the chest) through the server's
     * recipes. A dye must give the chest of its colour, the chest's own colour must give nothing. Then every step of
     * the goblin recipe tree, from rotten flesh to the blank, the staff, the ring and the green chest.
     */
    private static int dyeCheck(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int ok = 0;
        java.util.List<String> wrong = new java.util.ArrayList<>();
        for (net.minecraft.world.item.DyeColor from : net.minecraft.world.item.DyeColor.values()) {
            for (net.minecraft.world.item.DyeColor dye : net.minecraft.world.item.DyeColor.values()) {
                ItemStack chest = new ItemStack(GoblinLabour.GOBLIN_CHEST_ITEMS.get(from));
                ItemStack paint = new ItemStack(net.minecraft.world.item.Items.DYE.pick(dye));
                for (java.util.List<ItemStack> grid : java.util.List.of(java.util.List.of(chest, paint), java.util.List.of(paint, chest))) {
                    ItemStack result = craft(level, grid);
                    boolean good = from == dye ? result.isEmpty()
                            : result.is(GoblinLabour.GOBLIN_CHEST_ITEMS.get(dye)) && result.getCount() == 1;
                    if (good) ok++;
                    else wrong.add(from.getSerializedName() + "+" + dye.getSerializedName() + "=" + stackText(result));
                }
            }
        }
        ok += treeCheck(level, wrong);
        int okCount = ok;
        source.sendSuccess(() -> Component.literal("Dye check: ok=" + okCount + " wrong=" + wrong.size()
                + (wrong.isEmpty() ? "" : " " + wrong)), false);
        return wrong.isEmpty() ? 1 : 0;
    }

    /** Crafts each recipe of the goblin tree from its pattern; returns how many gave the right item. */
    private static int treeCheck(ServerLevel level, java.util.List<String> wrong) {
        net.minecraft.world.item.Item mp = GoblinLabour.GOBLIN_MEAT_PACK;
        java.util.Map<Character, net.minecraft.world.item.Item> key = java.util.Map.ofEntries(
                java.util.Map.entry('F', net.minecraft.world.item.Items.ROTTEN_FLESH), java.util.Map.entry('M', mp),
                java.util.Map.entry('R', net.minecraft.world.item.Items.REDSTONE), java.util.Map.entry('U', net.minecraft.world.item.Items.BUNDLE),
                java.util.Map.entry('E', net.minecraft.world.item.Items.SPIDER_EYE), java.util.Map.entry('L', net.minecraft.world.item.Items.LEATHER),
                java.util.Map.entry('G', net.minecraft.world.item.Items.GLOWSTONE), java.util.Map.entry('B', net.minecraft.world.item.Items.BONE),
                java.util.Map.entry('S', net.minecraft.world.item.Items.STRING), java.util.Map.entry('X', net.minecraft.world.item.Items.BONE_BLOCK),
                java.util.Map.entry('T', net.minecraft.world.item.Items.FLINT), java.util.Map.entry('Y', net.minecraft.world.item.Items.SLIME_BALL),
                java.util.Map.entry('O', net.minecraft.world.item.Items.HONEY_BOTTLE), java.util.Map.entry('h', GoblinLabour.GOBLIN_HEAD),
                java.util.Map.entry('c', GoblinLabour.GOBLIN_HEART), java.util.Map.entry('k', GoblinLabour.GOBLIN_SKELETON),
                java.util.Map.entry('l', GoblinLabour.GOBLIN_LIMBS), java.util.Map.entry('s', GoblinLabour.GOBLIN_SKIN),
                java.util.Map.entry('r', GoblinLabour.RAW_GOBLIN_BLANK), java.util.Map.entry('t', net.minecraft.world.item.Items.STICK),
                java.util.Map.entry('D', net.minecraft.world.item.Items.DIAMOND), java.util.Map.entry('g', net.minecraft.world.item.Items.GOLD_INGOT),
                java.util.Map.entry('C', net.minecraft.world.item.Items.CHEST));
        // pattern of 9 fields, '.' empty, and the item it must give
        java.util.List<java.util.Map.Entry<String, net.minecraft.world.item.Item>> tree = java.util.List.of(
                java.util.Map.entry("FF.FF....", mp),
                java.util.Map.entry("MRMRURMRM", GoblinLabour.GOBLIN_HEART),
                java.util.Map.entry("MEMLGLMEM", GoblinLabour.GOBLIN_HEAD),
                java.util.Map.entry("BSBSXSBSB", GoblinLabour.GOBLIN_SKELETON),
                java.util.Map.entry("SSSBBBTTT", GoblinLabour.GOBLIN_LIMBS),
                java.util.Map.entry("LYLYLYLYL", GoblinLabour.GOBLIN_SKIN),
                java.util.Map.entry("LOLOLOLOL", GoblinLabour.GOBLIN_SKIN),
                java.util.Map.entry("MhMlcsMkM", GoblinLabour.RAW_GOBLIN_BLANK),
                java.util.Map.entry("MhMsclMkM", GoblinLabour.RAW_GOBLIN_BLANK), // mirrored
                java.util.Map.entry("h...c...t", GoblinLabour.GOBLIN_STAFF),
                java.util.Map.entry("..h.c.t..", GoblinLabour.GOBLIN_STAFF), // mirrored
                java.util.Map.entry("DrDg.gggg", GoblinLabour.GOBLIN_RING),
                java.util.Map.entry(".M.MCM.M.", GoblinLabour.GOBLIN_CHEST_ITEM),
                java.util.Map.entry("FFF......", net.minecraft.world.item.Items.AIR)); // three flesh are no meat pack
        int ok = 0;
        for (java.util.Map.Entry<String, net.minecraft.world.item.Item> step : tree) {
            java.util.List<ItemStack> grid = new java.util.ArrayList<>();
            for (char c : step.getKey().toCharArray()) grid.add(c == '.' ? ItemStack.EMPTY : new ItemStack(key.get(c)));
            net.minecraft.world.item.crafting.CraftingInput input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid);
            var recipe = level.getServer().getRecipeManager()
                    .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
            ItemStack result = recipe.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
            boolean good = step.getValue() == net.minecraft.world.item.Items.AIR ? result.isEmpty() : result.is(step.getValue());
            if (good && step.getKey().contains("O")) { // the honey bottles must leave their glass bottles
                long bottles = recipe.orElseThrow().value().getRemainingItems(input).stream()
                        .filter(left -> left.is(net.minecraft.world.item.Items.GLASS_BOTTLE)).count();
                good = bottles == 4;
            }
            if (good) ok++;
            else wrong.add(step.getKey() + "=" + stackText(result));
        }
        net.minecraft.world.item.crafting.SingleRecipeInput raw =
                new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(GoblinLabour.RAW_GOBLIN_BLANK));
        for (var type : java.util.List.of(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                net.minecraft.world.item.crafting.RecipeType.SMOKING)) {
            ItemStack baked = level.getServer().getRecipeManager().getRecipeFor(type, raw, level)
                    .map(holder -> holder.value().assemble(raw)).orElse(ItemStack.EMPTY);
            if (baked.is(GoblinLabour.GOBLIN_BLANK)) ok++;
            else wrong.add(type + " raw_goblin_blank=" + stackText(baked));
        }
        return ok;
    }

    private static ItemStack craft(ServerLevel level, java.util.List<ItemStack> row) {
        net.minecraft.world.item.crafting.CraftingInput input = net.minecraft.world.item.crafting.CraftingInput.of(row.size(), 1, row);
        return level.getServer().getRecipeManager()
                .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static String stackText(net.minecraft.world.item.ItemStack stack) {
        return stack.isEmpty() ? "-" : stack.getCount() + "x" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Dev: the staff's chest assignment without a click (a FakePlayer cannot left-click a block). */
    private static int chest(CommandSourceStack source, BlockPos bedPos, @Nullable BlockPos chestPos) {
        GoblinBedBlockEntity bed = bed(source, bedPos);
        if (bed == null) return 0;
        bed.setDepositChest(chestPos);
        source.sendSuccess(() -> Component.literal("Deposit chest of " + bed.getGoblinName() + ": "
                + (chestPos == null ? "none" : chestPos.toShortString())), true);
        return 1;
    }

    /** Dev: the same for the whole ring crew. */
    private static int ringChest(CommandSourceStack source, @Nullable BlockPos chestPos) {
        RingCrew.Session session = RingCrew.of(ringId(ringTester(source.getLevel())));
        if (session == null) {
            source.sendFailure(Component.literal("No ring crew"));
            return 0;
        }
        session.setChest(chestPos);
        source.sendSuccess(() -> Component.literal("Crew chest: " + (chestPos == null ? "none" : chestPos.toShortString())), false);
        return 1;
    }

    private static int replant(CommandSourceStack source, BlockPos pos, boolean on) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        bed.setJob(bed.getJob().withReplant(on));
        source.sendSuccess(() -> Component.literal("Replant at " + pos.toShortString() + ": " + on), true);
        return 1;
    }

    private static int dig(CommandSourceStack source, BlockPos pos, String kindId, BlockPos origin, int width, int targetY, boolean stairs) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        Assignment.Kind kind = kindId.equalsIgnoreCase("up") ? Assignment.Kind.DIG_UP : Assignment.Kind.DIG_DOWN;
        int w = width % 2 == 0 ? width + 1 : width;
        Assignment assignment = new Assignment(kind, origin, Direction.NORTH, Math.min(5, w), 0, 0, targetY, stairs)
                .withFloorFrom(source.getLevel());
        StaffSelection.applyTo(bed, assignment);
        source.sendSuccess(() -> Component.literal("Order for " + bed.getGoblinName() + ": " + assignment), true);
        return 1;
    }

    private static int tunnel(CommandSourceStack source, BlockPos pos, BlockPos origin, String directionId, int width, int height, int length) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        Direction direction = Direction.byName(directionId.toLowerCase());
        if (direction == null || direction.getAxis().isVertical()) {
            source.sendFailure(Component.literal("Direction must be north, south, east or west"));
            return 0;
        }
        Assignment assignment = new Assignment(Assignment.Kind.TUNNEL, origin, direction, width, height, length, origin.getY(), false);
        StaffSelection.applyTo(bed, assignment);
        source.sendSuccess(() -> Component.literal("Order for " + bed.getGoblinName() + ": " + assignment), true);
        return 1;
    }

    /** Opens or closes a chest lid for everyone watching (the block event players send), for screenshots. */
    private static int lid(CommandSourceStack source, BlockPos pos, boolean open) {
        BlockState state = source.getLevel().getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) {
            source.sendFailure(Component.literal("No chest at " + pos.toShortString()));
            return 0;
        }
        source.getLevel().blockEvent(pos, state.getBlock(), 1, open ? 1 : 0);
        source.sendSuccess(() -> Component.literal("Lid at " + pos.toShortString() + (open ? " open" : " closed")), false);
        return 1;
    }

    // ---- ring tests ----------------------------------------------------------------------------------------------

    private static final UUID RING_TESTER_ID = new UUID(0L, 0xBEEFL);

    /** The stand-in player of the ring tests, carrying a ring in slot 0. It never joins the world; only its crew sees it. */
    private static FakePlayer ringTester(ServerLevel level) {
        FakePlayer tester = FakePlayer.get(level, new GameProfile(RING_TESTER_ID, "RingTester"));
        if (!tester.getInventory().getItem(0).is(GoblinLabour.GOBLIN_RING)) {
            tester.getInventory().setItem(0, new ItemStack(GoblinLabour.GOBLIN_RING));
        }
        RingInventory.ensureId(tester.getInventory().getItem(0));
        return tester;
    }

    private static UUID ringId(FakePlayer tester) {
        return RingInventory.ensureId(tester.getInventory().getItem(0));
    }

    private static int ringPlace(CommandSourceStack source, Vec3 pos, float yaw, boolean call) {
        ServerLevel level = source.getLevel();
        FakePlayer tester = ringTester(level);
        tester.snapTo(pos.x, pos.y, pos.z, yaw, 0.0f);
        tester.setYHeadRot(yaw);
        if (call && RingCrew.of(ringId(tester)) == null) RingCrew.toggle(level, tester, tester.getInventory().getItem(0));
        RingCrew.Session session = RingCrew.of(ringId(tester));
        int size = session == null ? 0 : session.goblins().size();
        source.sendSuccess(() -> Component.literal("RingTester at " + tester.blockPosition().toShortString() + ", crew of " + size), false);
        return 1;
    }

    private static int ringToggle(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        FakePlayer tester = ringTester(level);
        RingCrew.toggle(level, tester, tester.getInventory().getItem(0));
        RingCrew.Session session = RingCrew.of(ringId(tester));
        int size = session == null ? 0 : session.goblins().size();
        source.sendSuccess(() -> Component.literal("Ring toggled, crew of " + size), false);
        return 1;
    }

    private static int ringStatus(CommandSourceStack source) {
        FakePlayer tester = ringTester(source.getLevel());
        UUID id = ringId(tester);
        StringBuilder sb = new StringBuilder("ring:");
        RingContainer ring = RingInventory.open(tester, id);
        if (ring != null) {
            for (int i = 0; i < ring.getContainerSize(); i++) {
                ItemStack stack = ring.getItem(i);
                if (!stack.isEmpty()) sb.append(' ').append(stack.getCount()).append('x').append(stack.getItem());
            }
        }
        sb.append(" | tester=").append(tester.blockPosition().toShortString().replace(" ", ""));
        RingCrew.Session session = RingCrew.of(id);
        if (session == null) {
            sb.append(" | crew=-");
        } else {
            sb.append(" | crew=").append(session.goblins().size()).append(" left=").append(session.ticksLeft() / 20)
                    .append("s ores=").append(session.ores().size()).append(" vein=").append(session.vein().size())
                    .append(" assist=").append(session.assistFocus() == null ? "-" : session.assistFocus().toShortString().replace(" ", ""));
            for (GoblinEntity goblin : session.goblins()) {
                sb.append(" | ").append(goblin.goblinName())
                        .append(String.format(Locale.ROOT, " pos=%.1f,%.1f,%.1f ", goblin.getX(), goblin.getY(), goblin.getZ()))
                        .append(goblin.crewDebug(tester));
            }
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    /** The stand-in picks every goblin of its crew with the staff (as its left-clicks would). */
    /** Puts an enchanted book into the first free book slot of the stand-in's ring (its crew gets the enchantment). */
    private static int ringBook(CommandSourceStack source, Holder.Reference<Enchantment> enchantment, int level) {
        FakePlayer tester = ringTester(source.getLevel());
        RingBooks books = RingInventory.books(tester, ringId(tester));
        if (books == null) return 0;
        for (int i = 0; i < RingBooks.SIZE; i++) {
            if (!books.getItem(i).isEmpty()) continue;
            books.setItem(i, EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, level)));
            books.setChanged();
            int slot = i;
            source.sendSuccess(() -> Component.literal("Ring book slot " + slot + ": " + enchantment.getRegisteredName() + " " + level), false);
            return 1;
        }
        source.sendFailure(Component.literal("Both book slots are full"));
        return 0;
    }

    /** Stands in for the ring's player breaking a natural block (setblock does not fire the break event). */
    private static int ringAssist(CommandSourceStack source, BlockPos pos) {
        RingCrew.Session session = RingCrew.of(ringId(ringTester(source.getLevel())));
        if (session == null) {
            source.sendFailure(Component.literal("No ring crew"));
            return 0;
        }
        session.assist(pos);
        source.sendSuccess(() -> Component.literal("Ring crew helps dig at " + pos.toShortString()), false);
        return 1;
    }

    /** Lets go of every goblin the ring's stand-in has picked with the staff, as a second click on each would. */
    private static int ringDeselect(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        FakePlayer tester = ringTester(level);
        StaffSelection.clear(level, tester);
        source.sendSuccess(() -> Component.literal("Selected " + StaffSelection.count(level, tester)), false);
        return 1;
    }

    private static int ringSelect(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        FakePlayer tester = ringTester(level);
        RingCrew.Session session = RingCrew.of(ringId(tester));
        if (session == null) {
            source.sendFailure(Component.literal("No ring crew"));
            return 0;
        }
        for (GoblinEntity goblin : session.goblins()) {
            if (goblin.following() == null) StaffSelection.toggle(level, tester, goblin);
        }
        int selected = StaffSelection.count(level, tester);
        source.sendSuccess(() -> Component.literal("Selected " + selected), false);
        return 1;
    }

    /** A tunnel order from the stand-in's staff to its picked goblins. */
    private static int ringTunnel(CommandSourceStack source, BlockPos origin, String directionId, int width, int height, int length) {
        Direction direction = Direction.byName(directionId.toLowerCase(Locale.ROOT));
        if (direction == null || direction.getAxis().isVertical()) {
            source.sendFailure(Component.literal("Direction must be north, south, east or west"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        Assignment assignment = new Assignment(Assignment.Kind.TUNNEL, origin, direction, width, height, length, origin.getY(), false);
        Component result = StaffSelection.assign(level, ringTester(level), assignment);
        source.sendSuccess(() -> Component.literal("Order: " + result.getString()), false);
        return 1;
    }

    /** Dev: the selected crew goblins dig a shaft up from the ceiling block {@code origin}, without stairs. */
    private static int ringDigUp(CommandSourceStack source, BlockPos origin, int width, int targetY) {
        ServerLevel level = source.getLevel();
        int w = Math.min(5, width % 2 == 0 ? width + 1 : width);
        Assignment assignment = new Assignment(Assignment.Kind.DIG_UP, origin, Direction.NORTH, w, 0, 0, targetY, false)
                .withFloorFrom(level);
        Component result = StaffSelection.assign(level, ringTester(level), assignment);
        source.sendSuccess(() -> Component.literal("Order: " + result.getString()), false);
        return 1;
    }

    /** Empties the tester's ring, so a scene that filled it does not leave the next one with nowhere to put loot. */
    private static int ringEmpty(CommandSourceStack source) {
        FakePlayer tester = ringTester(source.getLevel());
        RingContainer ring = RingInventory.open(tester, ringId(tester));
        if (ring == null) return 0;
        ring.clearContent();
        ring.setChanged();
        source.sendSuccess(() -> Component.literal("Ring emptied"), false);
        return 1;
    }

    private static int ringGive(CommandSourceStack source, ItemStack stack, int count) {
        FakePlayer tester = ringTester(source.getLevel());
        RingContainer ring = RingInventory.open(tester, ringId(tester));
        if (ring == null) return 0;
        int left = count;
        while (left > 0) {
            ItemStack part = stack.copyWithCount(Math.min(left, stack.getMaxStackSize()));
            int before = part.getCount();
            ItemStack rest = ring.addItem(part);
            left -= before - rest.getCount();
            if (!rest.isEmpty()) break;
        }
        ring.setChanged();
        int given = count - left;
        source.sendSuccess(() -> Component.literal("Ring got " + given + "x" + stack.getItem()), false);
        return 1;
    }

    /** Throws an item the way a player does, with the ring's stand-in as its thrower, to test that a crew fetches it. */
    private static int ringDrop(CommandSourceStack source, ItemStack stack) {
        ServerLevel level = source.getLevel();
        FakePlayer tester = ringTester(level);
        // thrown like a player throws (Player.drop): from the eyes, 0.3 blocks per tick along the look, a little up
        ItemEntity item = new ItemEntity(level, tester.getX(), tester.getEyeY() - 0.3, tester.getZ(), stack);
        float yaw = tester.getYRot() * Mth.DEG_TO_RAD, pitch = tester.getXRot() * Mth.DEG_TO_RAD;
        item.setDeltaMovement(-Mth.sin(yaw) * Mth.cos(pitch) * 0.3, -Mth.sin(pitch) * 0.3 + 0.1, Mth.cos(yaw) * Mth.cos(pitch) * 0.3);
        item.setThrower(tester);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        source.sendSuccess(() -> Component.literal("RingTester threw " + stack.getItem()
                + " at " + item.blockPosition().toShortString()), false);
        return 1;
    }

    private static int ringExpire(CommandSourceStack source, int seconds) {
        RingCrew.Session session = RingCrew.of(ringId(ringTester(source.getLevel())));
        if (session == null) {
            source.sendFailure(Component.literal("No ring crew"));
            return 0;
        }
        session.setTicksLeft(seconds * 20);
        source.sendSuccess(() -> Component.literal("Ring crew leaves in " + seconds + " s"), false);
        return 1;
    }

    /** Takes everything out of the goblin's storage, like a player emptying it through the goblin's screen. */
    private static int emptyStorage(CommandSourceStack source, BlockPos pos) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        GoblinEntity goblin = bed.findGoblin(source.getLevel());
        if (goblin == null) {
            source.sendFailure(Component.literal("No goblin at " + pos.toShortString()));
            return 0;
        }
        for (int i = GoblinEntity.HOTBAR_SIZE; i < goblin.storageEnd(); i++) goblin.getInventory().setItem(i, ItemStack.EMPTY);
        goblin.getInventory().setChanged();
        source.sendSuccess(() -> Component.literal("Emptied the storage of " + goblin.goblinName()), true);
        return 1;
    }

    private static int fill(CommandSourceStack source, BlockPos pos, ItemStack stack) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        GoblinEntity goblin = bed.findGoblin(source.getLevel());
        if (goblin == null) {
            source.sendFailure(Component.literal("No goblin at " + pos.toShortString()));
            return 0;
        }
        for (int i = GoblinEntity.HOTBAR_SIZE; i < goblin.storageEnd(); i++) {
            ItemStack full = stack.copy();
            full.setCount(full.getMaxStackSize());
            goblin.getInventory().setItem(i, full);
        }
        source.sendSuccess(() -> Component.literal("Filled the storage of " + goblin.goblinName() + " with " + stack.getItem()), true);
        return 1;
    }

    private static int tool(CommandSourceStack source, BlockPos pos, int slot, ItemStack stack) {
        GoblinBedBlockEntity bed = bed(source, pos);
        if (bed == null) return 0;
        GoblinEntity goblin = bed.findGoblin(source.getLevel());
        if (goblin == null) {
            source.sendFailure(Component.literal("No goblin at " + pos.toShortString()));
            return 0;
        }
        goblin.getInventory().setItem(slot, stack);
        source.sendSuccess(() -> Component.literal("Slot " + slot + " of " + goblin.goblinName() + " = " + stack.getItem()), true);
        return 1;
    }
}
