package uhc.core.data;

/** A place for a control point, with the lower case Minecraft name of its biome. */
public record ControlPointLocation(Location location, String biome) {}
