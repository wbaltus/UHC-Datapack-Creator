package uhc.core.data;

/** The position of a block, without a world. */
public record Location(int x, int y, int z) {

    @Override
    public String toString() {
        return x + ", " + y + ", " + z;
    }
}
