package dev.groundwave.mount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class MountSlewerTest {
	@Test
	void tripodHeightAndLimitsClampThenSlewSmoothly() {
		MountSlewer s = new MountSlewer(MountKind.TRIPOD_127);
		s.snap(0, 0, 0);
		s.setTarget(400, 200, 5);
		assertEquals(40, s.targetYaw(), 0.001);
		assertEquals(90, s.targetPitch(), 0.001);
		assertEquals(1.27f, s.targetHeightMeters(), 1e-5);
		s.tick();
		assertEquals(3, s.yaw(), 0.001);
		assertEquals(2, s.pitch(), 0.001);
		assertEquals(0.05f, s.heightMeters(), 1e-5);
	}

	@Test
	void yawTakesShortestArcAcrossWrap() {
		assertEquals(-20, MountSlewer.wrap(340), 0.001);
		assertEquals(20, MountSlewer.wrap(-340), 0.001);
		MountSlewer s = new MountSlewer(MountKind.MOUNT_2M);
		s.snap(170, 0, 0);
		s.setTarget(-170, 0, 0);
		s.tick();
		assertTrue(s.yaw() > 170, "should move +3 through 180, not turn backwards");
		assertEquals(173, s.yaw(), 0.001);
	}

	@Test
	void smallBaseIsWhipOnlyAndFixedHeight() {
		assertTrue(MountKind.SMALL_BASE.whipOnly);
		assertTrue(MountKind.MOUNT_1M.acceptsYagi());
		assertEquals(0, new MountSlewer(MountKind.SMALL_BASE).targetHeightMeters(), 0.001);
	}
}

