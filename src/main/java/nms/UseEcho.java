package nms;

/**
 * Which "using item" flags not to send a client that drew by itself. {@code LocalPlayer.onSyncedDataUpdated} starts or
 * stops the use off OUR flag, a round trip late: after a quick tap it drew again, slowed, with the button up. Netty
 * thread only.
 */
final class UseEcho {
	private boolean drew, released;

	void clicked(boolean clientHasArrow) {
		drew = clientHasArrow;
		released = false;
	}

	void released() {
		released = true;
	}

	/** Swallow this flag? "On" while the draw is the client's; "off" only when the client ended it, never ours. */
	boolean swallows(boolean using) {
		if(using) return drew;
		boolean own = drew && released;
		drew = false;
		return own;
	}
}
