package nms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UseEchoTest {

	@Test
	void aTapWithTheArrowHearsNothingBack() {
		UseEcho e = new UseEcho();
		e.clicked(true);
		e.released();
		assertTrue(e.swallows(true));
		assertTrue(e.swallows(false));
	}

	@Test
	void withoutTheArrowTheFlagIsTheOnlyDraw() {
		UseEcho e = new UseEcho();
		e.clicked(false);
		assertFalse(e.swallows(true));
		e.released();
		assertFalse(e.swallows(false));
	}

	@Test
	void aStopOfOursStillLands() {
		UseEcho e = new UseEcho();
		e.clicked(true);
		assertTrue(e.swallows(true));
		assertFalse(e.swallows(false), "the client never let go: refused or ended here");
		assertFalse(e.swallows(true), "and the next use isn't the click's");
	}
}
