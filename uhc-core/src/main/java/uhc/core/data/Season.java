package uhc.core.data;

import java.time.LocalDate;

/** A season that was played. Seasons in parts have a decimal, such as 45.1. */
public record Season(double id, int players, LocalDate date) {}
