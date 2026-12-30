package goblinlabour.entity;

import goblinlabour.GoblinLabour;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * Vanilla's move control, except for a goblin on scaffold. The column block at its feet has a collision shape, so
 * vanilla jumps there and switches to JUMPING, which keeps walking on the old heading and ignores new wanted positions
 * until the mob lands. In a column it lands at the foot or on the top: the goblin walked out of its column on the way
 * and fell, or was carried up an old column it only wanted to walk out of. While the climber moves it, and in scaffold
 * whenever it does not want to go up, the goblin only steers towards the wanted position; the climber decides about
 * jumping.
 */
public class GoblinMoveControl extends MoveControl<GoblinEntity> {
    /** The climber moves the goblin every tick, or every other one when the goal selector skips. */
    private static final int CLIMBER_TICKS = 2;
    /** A wanted position this far above the feet is one to climb to. */
    private static final double UP = 0.5;

    public GoblinMoveControl(GoblinEntity goblin) {
        super(goblin);
    }

    private boolean steersOnly() {
        if (mob.tickCount - mob.climber().lastUsedTick() <= CLIMBER_TICKS) return true;
        return (mob.isShiftKeyDown() || wantedY < mob.getY() + UP) && mob.level().getBlockState(mob.blockPosition()).is(GoblinLabour.GOBLIN_SCAFFOLD);
    }

    @Override
    public void setWantedPosition(double x, double y, double z, double speed) {
        super.setWantedPosition(x, y, z, speed);
        if (steersOnly()) operation = Operation.MOVE_TO;
    }

    @Override
    public void tick() {
        if ((operation != Operation.MOVE_TO && operation != Operation.JUMPING) || !steersOnly()) {
            super.tick();
            return;
        }
        boolean steer = operation == Operation.MOVE_TO;
        operation = Operation.WAIT;
        double dx = wantedX - mob.getX(), dy = wantedY - mob.getY(), dz = wantedZ - mob.getZ();
        if (!steer || dx * dx + dy * dy + dz * dz < MIN_SPEED_SQR) {
            mob.setZza(0.0f);
            return;
        }
        float yaw = (float) Mth.atan2(dz, dx) * Mth.RAD_TO_DEG - 90.0f;
        mob.setYRot(rotlerp(mob.getYRot(), yaw, MAX_TURN));
        mob.setSpeed((float) (speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
    }
}
