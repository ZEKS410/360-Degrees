package dev.threesixty;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

public final class SpinController {
	private enum State { IDLE, SPINNING, AIMING }

	private static final float AIM_DURATION = 2.0f; // секунды аима после оборота
	private static final double AIM_RANGE = 8.0;

	private static State state = State.IDLE;
	private static long lastNanos = 0L;

	private static float elapsed;
	private static float prevProgress;
	private static float aimRemaining;

	private static LivingEntity lastHit;
	private static LivingEntity aimTarget;

	private SpinController() {}

	/** Вызывается при каждом ударе игрока по сущности. */
	public static void onHit(Entity entity) {
		if (!ThreeSixtyConfig.get().enabled) return;
		if (state == State.SPINNING) return; // уже крутимся

		lastHit = entity instanceof LivingEntity le ? le : null;
		state = State.SPINNING;
		elapsed = 0f;
		prevProgress = 0f;
		lastNanos = System.nanoTime();
	}

	/** Вызывается каждый кадр. */
	public static void frame(MinecraftClient mc) {
		long now = System.nanoTime();
		float dt = lastNanos == 0L ? 0f : (now - lastNanos) / 1_000_000_000f;
		lastNanos = now;
		dt = Math.min(dt, 0.1f);

		ClientPlayerEntity player = mc.player;
		ThreeSixtyConfig cfg = ThreeSixtyConfig.get();

		if (player == null || mc.world == null || mc.currentScreen != null || !cfg.enabled) {
			state = State.IDLE;
			return;
		}

		switch (state) {
			case SPINNING -> {
				float duration = 1.0f / cfg.speed;
				elapsed += dt;
				float t = Math.min(1f, elapsed / duration);
				float progress = ease(t, cfg.smoothness);
				float delta = (progress - prevProgress) * 360f;
				prevProgress = progress;

				setLook(player, player.getYaw() + delta, player.getPitch());

				if (t >= 1f) {
					state = State.AIMING;
					aimRemaining = AIM_DURATION;
					aimTarget = pickTarget(mc, player);
				}
			}
			case AIMING -> {
				aimRemaining -= dt;
				if (aimRemaining <= 0f) {
					state = State.IDLE;
					aimTarget = null;
					return;
				}
				if (aimTarget == null || !aimTarget.isAlive() || aimTarget.squaredDistanceTo(player) > AIM_RANGE * AIM_RANGE * 4) {
					aimTarget = pickTarget(mc, player);
				}
				if (aimTarget == null) return;

				Vec3d from = player.getEyePos();
				Vec3d to = aimTarget.getBoundingBox().getCenter();
				double dx = to.x - from.x;
				double dy = to.y - from.y;
				double dz = to.z - from.z;
				float targetYaw = (float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90f;
				float targetPitch = (float) -(MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI);

				// Чем больше плавность — тем медленнее наводка
				float k = 40f - 34f * cfg.smoothness;
				float alpha = 1f - (float) Math.exp(-k * dt);

				float yaw = player.getYaw() + MathHelper.wrapDegrees(targetYaw - player.getYaw()) * alpha;
				float pitch = player.getPitch() + (targetPitch - player.getPitch()) * alpha;
				setLook(player, yaw, MathHelper.clamp(pitch, -90f, 90f));
			}
			default -> {}
		}
	}

	/** 0..1 -> 0..1; smoothness 0 = линейно, 1 = smoothstep. */
	private static float ease(float t, float smoothness) {
		float smooth = t * t * (3f - 2f * t);
		return t + (smooth - t) * smoothness;
	}

	private static LivingEntity pickTarget(MinecraftClient mc, ClientPlayerEntity player) {
		if (lastHit != null && lastHit.isAlive() && lastHit.squaredDistanceTo(player) <= AIM_RANGE * AIM_RANGE) {
			return lastHit;
		}
		Box box = player.getBoundingBox().expand(AIM_RANGE);
		List<LivingEntity> list = mc.world.getEntitiesByClass(
				LivingEntity.class, box,
				e -> e != player && e.isAlive() && !e.isSpectator() && e.squaredDistanceTo(player) <= AIM_RANGE * AIM_RANGE
		);
		return list.stream().min(Comparator.comparingDouble(e -> e.squaredDistanceTo(player))).orElse(null);
	}

	private static void setLook(ClientPlayerEntity p, float yaw, float pitch) {
		p.setYaw(yaw);
		p.setPitch(pitch);
		p.prevYaw = yaw;
		p.prevPitch = pitch;
		p.setHeadYaw(yaw);
		p.setBodyYaw(yaw);
	}
}
