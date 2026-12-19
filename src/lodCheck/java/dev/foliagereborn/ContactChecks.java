package dev.foliagereborn;

public final class ContactChecks {
    private static final ContactField FIELD = new ContactField();
    private static final float[] BODY = new float[4 * ContactField.LIMIT];
    private static final float[] PUSH = new float[BODY.length];

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void move(int id, boolean player, double x, double speed) {
        FIELD.move(id, player, x, 1, 2, speed, 0, 0, 0.6f, 1.8f, x * x);
    }

    private static int size() {
        return FIELD.write(0, 0, 0, 0, 12, 0.9f, BODY, PUSH);
    }

    public static void main(String[] args) {
        move(1, true, 0, 0);
        move(2, false, 1, 4);
        require(size() == 0, "Idle actors and teleports should not move foliage");
        double far = 29_000_000;
        move(1, true, far + 0.25, 0.25);
        require(FIELD.write(far, 0, 0, 0.5f, 12, 0.9f, BODY, PUSH) == 1, "Missing sample");
        require(BODY[0] == 0.125f && Math.abs(BODY[3] - 1.2f) < 1e-5 && PUSH[3] == 0.9f,
                "Camera-relative interpolation or capsule dimensions changed");
        FIELD.clear();
        move(1, true, 0, 0.25);
        FIELD.tick(12, true, true);
        move(1, true, 0.25, 0.25);
        require(size() == 1, "Short steps should refresh the same sample");
        move(2, false, 3, -0.25);
        require(size() == 2 && PUSH[4] == -1, "Missing mob motion");
        FIELD.tick(12, true, false);
        require(size() == 1 && PUSH[0] > 0, "Mob switch also removed player");
        float previous = PUSH[0];
        for (int tick = 2; tick < 12; tick++) {
            FIELD.tick(12, true, true);
            require(size() == 1 && PUSH[0] > 0 && PUSH[0] < previous, "Recovery should decay smoothly");
            previous = PUSH[0];
        }
        FIELD.tick(12, true, true);
        require(size() == 0, "Motion should expire");
        for (int i = 24; i >= 1; i--) move(i, true, i, 0.2);
        require(size() == ContactField.LIMIT, "Unexpected budget");
        for (int i = 0; i < BODY.length; i += 4) {
            require(BODY[i] < ContactField.LIMIT + 1, "Distant actor displaced a nearer one");
        }
        FIELD.tick(12, false, true);
        require(size() == 0, "Player switch did not clear samples");
        move(1, false, 0, 0.1);
        FIELD.clear();
        require(size() == 0, "World change left stale motion");
    }
}
