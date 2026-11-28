package mmx.x6.game;

public final class Quake {

    private int time;
    private int amount;
    private int period;
    private int counter;
    private int sign;

    // TODO: the arguments are read as (updates, px, updates per direction) and the time byte as unsigned; the camera code that reads them is not in the docs (docs/gaps.md, "Screen shake")
    public void start(int a, int b, int c) {
        time = a & 0xFF;
        amount = b & 0xFF;
        period = Math.max(1, c & 0xFF);
        counter = period;
        sign = 1;
    }

    // TODO: the offset is +b for c updates, then -b for c updates, and so on, on the y axis only (docs/gaps.md, "Screen shake")
    public int step() {
        if (time == 0) {
            return 0;
        }
        int offset = sign * amount;
        if (--counter == 0) {
            sign = -sign;
            counter = period;
        }
        time--;
        return offset;
    }

    public void stop() {
        time = 0;
    }

    public boolean running() {
        return time > 0;
    }

    public int time() {
        return time;
    }
}
