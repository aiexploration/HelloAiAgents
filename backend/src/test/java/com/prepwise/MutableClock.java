package com.prepwise;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * A {@link Clock} whose instant tests set explicitly, so that time-dependent behaviour
 * such as sign-in pauses and weekly deadlines can be exercised deterministically.
 */
public final class MutableClock extends Clock {

	private volatile Instant instant;

	public MutableClock(Instant instant) {
		this.instant = instant;
	}

	/**
	 * Move the clock to the given instant.
	 * @param instant the new current instant
	 */
	public void setInstant(Instant instant) {
		this.instant = instant;
	}

	@Override
	public ZoneId getZone() {
		return ZoneOffset.UTC;
	}

	@Override
	public Clock withZone(ZoneId zone) {
		if (ZoneOffset.UTC.equals(zone)) {
			return this;
		}
		return new ZonedView(this, zone);
	}

	@Override
	public Instant instant() {
		return this.instant;
	}

	/**
	 * A view of a {@link MutableClock} in another time zone that follows its instant.
	 */
	private static final class ZonedView extends Clock {

		private final MutableClock source;

		private final ZoneId zone;

		private ZonedView(MutableClock source, ZoneId zone) {
			this.source = source;
			this.zone = zone;
		}

		@Override
		public ZoneId getZone() {
			return this.zone;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this.source.withZone(zone);
		}

		@Override
		public Instant instant() {
			return this.source.instant();
		}

	}

}
