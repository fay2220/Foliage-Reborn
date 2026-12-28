package net.minecraft.core;

// Only the direction operations used by SprigMeshes in the headless checks.
public enum Direction {
    DOWN(0,-1,0), UP(0,1,0), NORTH(0,0,-1), SOUTH(0,0,1), WEST(-1,0,0), EAST(1,0,0);
    private final int x, y, z;

    Direction(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
    public int getStepX() { return x; }
    public int getStepY() { return y; }
    public int getStepZ() { return z; }

    public static Direction getNearest(float x, float y, float z) {
        Direction result = DOWN;
        float best = -1;
        for (var d : values()) {
            float dot = d.x * x + d.y * y + d.z * z;
            if (dot > best) {
                best = dot;
                result = d;
            }
        }
        return result;
    }
}
