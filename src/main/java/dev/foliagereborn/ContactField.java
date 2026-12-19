package dev.foliagereborn;

/** A small world-space trail. Only numeric samples survive a tick, never entities or worlds. */
final class ContactField {
    static final int LIMIT = 8;
    private final Sample[] samples = new Sample[LIMIT];

    private static final class Sample {
        int entity, age;
        boolean player;
        double x, y, z, originX, originY, originZ, priority;
        double vx, vy, vz;
        float dx, dy, dz, width, height, speed;
    }

    ContactField() {
        for (int i = 0; i < LIMIT; i++) samples[i] = new Sample();
        clear();
    }

    void clear() {
        for (var s : samples) s.age = -1;
    }

    void tick(int recovery, boolean players, boolean mobs) {
        for (var s : samples) {
            if (s.age >= 0 && (++s.age >= recovery || !(s.player ? players : mobs))) s.age = -1;
        }
    }

    void move(int id, boolean player, double x, double y, double z, double vx, double vy, double vz,
              float width, float height, double distanceSquared) {
        double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
        // Ignore idle position noise and jumps in network coordinates.
        if (!(speed > 0.008 && speed <= 2.0)) return;
        Sample target = null;
        boolean refresh = false;
        double lowest = Double.POSITIVE_INFINITY;
        double priority = 1 / (1 + distanceSquared);
        for (var s : samples) {
            if (s.age >= 0 && s.entity == id && s.player == player) {
                double a = s.originX - x, b = s.originY - y, c = s.originZ - z;
                if (a * a + b * b + c * c < 0.25) {
                    target = s;
                    refresh = true;
                    break;
                }
            }
            double score = s.age < 0 ? -1 : s.priority / (1 + s.age);
            if (score < lowest) {
                lowest = score;
                target = s;
            }
        }
        if (target == null || (!refresh && lowest > priority)) return;
        if (!refresh) {
            target.originX = x;
            target.originY = y;
            target.originZ = z;
        }
        target.entity = id;
        target.player = player;
        target.age = 0;
        target.priority = priority;
        target.x = x;
        target.y = y;
        target.z = z;
        target.vx = vx;
        target.vy = vy;
        target.vz = vz;
        target.width = width;
        target.height = height;
        target.dx = (float) (vx / speed);
        target.dy = (float) (vy / speed);
        target.dz = (float) (vz / speed);
        target.speed = (float) Math.min(1, speed / 0.22);
    }

    int write(double x, double y, double z, float partial, int recovery, float reach,
              float[] bodies, float[] pushes) {
        int count = 0;
        for (var s : samples) {
            if (s.age < 0) continue;
            float t = Math.min(1, (s.age + partial) / recovery);
            float weight = s.speed * (1 - t * t * (3 - 2 * t));
            int offset = 4 * count++;
            float back = s.age == 0 ? 1 - partial : 0;
            bodies[offset] = (float) (s.x - x - back * s.vx);
            bodies[offset + 1] = (float) (s.y - y - back * s.vy);
            bodies[offset + 2] = (float) (s.z - z - back * s.vz);
            bodies[offset + 3] = s.width * 0.5f + reach;
            pushes[offset] = s.dx * weight;
            pushes[offset + 1] = s.dy * weight;
            pushes[offset + 2] = s.dz * weight;
            pushes[offset + 3] = s.height * 0.5f;
        }
        return count;
    }
}
