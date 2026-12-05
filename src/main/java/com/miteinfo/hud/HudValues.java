package com.miteinfo.hud;

final class HudValues {
    private HudValues() {}

    record Time(long day, int hour, int minute, int second) {
        static Time fromTicks(long ticks) {
            int withinDay = Math.floorMod(ticks, 24_000);
            long day = Math.floorDiv(ticks + 6_000, 24_000) + 1;
            int seconds = (withinDay + 6_000) % 24_000 * 18 / 5;
            return new Time(day, seconds / 3600, seconds / 60 % 60, seconds % 60);
        }
    }

    static int direction(float yaw) {
        return Math.floorMod(Math.round((yaw % 360) / 90), 4);
    }

    static String axisKey(int direction) {
        return switch (Math.floorMod(direction, 4)) {
            case 0 -> "z_positive";
            case 1 -> "x_negative";
            case 2 -> "z_negative";
            default -> "x_positive";
        };
    }

    static final class Frames {
        static final long SECOND = 1_000_000_000L;
        private static final int SIZE = 8192;
        private final long[] durations = new long[SIZE];
        private final long[] endTimes = new long[SIZE];
        private final long[] scratch = new long[SIZE];
        private int next, count;
        private long previous, lastUpdate;
        private boolean started;
        private double low = Double.NaN;

        void reset() {
            started = false;
            next = count = 0;
            low = Double.NaN;
        }

        double sample(long now) {
            if (!started || now - previous > 2 * SECOND) {
                reset();
                started = true;
                previous = lastUpdate = now;
                return low;
            }
            if (now <= previous) return low;
            durations[next] = now - previous;
            endTimes[next] = now;
            previous = now;
            next = (next + 1) % SIZE;
            count = Math.min(count + 1, SIZE);
            if (now - lastUpdate < SECOND / 4) return low;
            lastUpdate = now;
            int used = 0;
            long span = 0;
            for (int i = 0; i < count; i++) {
                int index = (next - i - 1 + SIZE) % SIZE;
                if (now - endTimes[index] >= 5 * SECOND) break;
                scratch[used++] = durations[index];
                span += durations[index];
            }
            if (used < 10 || span < SECOND) return low = Double.NaN;
            int worst = (used + 99) / 100;
            long sum = sumLargest(scratch, used, worst);
            return low = (double) SECOND * worst / sum;
        }

        static long sumLargest(long[] values, int length, int amount) {
            if (amount < 1 || amount > length) throw new IllegalArgumentException("amount outside sample range");
            int target = length - amount;
            int left = 0;
            int right = length - 1;
            while (left < right) {
                int middle = left + ((right - left) >>> 1);
                long pivot = median(values[left], values[middle], values[right]);
                int lower = left;
                int current = left;
                int upper = right;
                while (current <= upper) {
                    if (values[current] < pivot) {
                        swap(values, lower++, current++);
                    } else if (values[current] > pivot) {
                        swap(values, current, upper--);
                    } else {
                        current++;
                    }
                }
                if (target < lower) right = lower - 1;
                else if (target > upper) left = upper + 1;
                else break;
            }

            long sum = 0;
            for (int i = target; i < length; i++) sum += values[i];
            return sum;
        }

        private static long median(long a, long b, long c) {
            if (a < b) return b < c ? b : (a < c ? c : a);
            return a < c ? a : (b < c ? c : b);
        }

        private static void swap(long[] values, int a, int b) {
            long value = values[a];
            values[a] = values[b];
            values[b] = value;
        }
    }
}
