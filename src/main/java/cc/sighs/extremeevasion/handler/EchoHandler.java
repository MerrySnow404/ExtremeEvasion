package cc.sighs.extremeevasion.handler;

import cc.sighs.extremeevasion.Config;
import cc.sighs.extremeevasion.ExtremeEvasionEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EchoHandler {
    public static final ThreadLocal<Boolean> modifiesBoundingBoxAndPos = ThreadLocal.withInitial(() -> false);
    public static Entity currentEntity;

    public static boolean shouldModifyFor(Entity entity) {
        return !Config.ENTITY_TYPE_BLACKLIST.contains(entity.getType());
    }

    public static boolean shouldModifyBoundingBox(Object object) {
        return modifiesBoundingBoxAndPos.get() && object instanceof Player player && ExtremeEvasionEvents.hasActiveExtremeEvasionWindow(player);
    }

    public static Vec3 getEvasionPosition(Player player, Vec3 original) {
        if (!shouldModifyPosition(player)) return original;
        AABB startAABB = ExtremeEvasionEvents.getExtremeEvasionStartAABB(player);
        Vec3 start = new Vec3((startAABB.minX + startAABB.maxX) * 0.5D, startAABB.minY, (startAABB.minZ + startAABB.maxZ) * 0.5D);
        Vec3 target = currentEntity.position();
        Vec3 movement = original.subtract(start);
        double movementLengthSqr = movement.lengthSqr();
        if (movementLengthSqr <= 1.0E-12D) return start;
        double segmentTime = target.subtract(start).dot(movement) / movementLengthSqr;
        segmentTime = Math.clamp(segmentTime, 0.0D, 1.0D);
        return start.add(movement.scale(segmentTime));
    }

    public static boolean shouldModifyPosition(Player player) {
        return modifiesBoundingBoxAndPos.get() && currentEntity != null && ExtremeEvasionEvents.hasActiveExtremeEvasionWindow(player);
    }
}
