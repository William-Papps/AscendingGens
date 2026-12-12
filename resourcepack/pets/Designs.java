import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;

/** 20B: what every pet looks like (by pet id), and the 18 egg looks. Huge pets reuse their egg's Mythic design plus a crown. */
public class Designs extends Kit {

    /** move: swim / fly / hover (float next to you) or walk (stays on the ground). build returns where a crown would sit. */
    record Design(String move, double[] cam, Supplier<double[]> build) {}
    static final Map<String, Design> D = new HashMap<>();
    static void d(String id, String move, double[] cam, Supplier<double[]> b) { D.put(id, new Design(move, cam, b)); }

    static final int GOLD = 0xFFC83D, GOLD_D = 0xC98A12;

    /** Thin winding lines (lava veins, grooves) where smooth noise crosses one half: for paint(). */
    static Pt veins(int col, double scale, double thr, int seed) {
        return (x, y, z) -> Math.abs(noise(x / scale, y / scale, z / scale, seed) - 0.5) < thr ? col : 0;
    }

    static void designs() {
        shallows(); tidePool(); kelp(); seagrass(); coral(); pearl(); lagoon(); mangrove(); shipwreck();
        ocean(); hurricane(); glacier(); hadal(); biolum(); volcanic(); atlantis(); abyss(); throne();
    }

    // ================================================================ 1 Shallows
    static void shallows() {
        d("cod", "swim", SIDE, () -> {
            double[] top = fish(34, 13, 9, 0x8C8A58, 0xEFE8D2, 0xA19A6A, 0, true);
            paint(behind(-18), over(spots(c(0), 0x5F5B37, 1.6, 0.7, 3), 0.5));
            line2(v(4.4, 0.4, -11), v(2.5, 0.4, 8), 0xDCD5B4);
            fill(C(v(0, -5.0, -15), v(0, -7.6, -14.2), 0.65), 0xC9BE96);
            return top;
        });
        d("salmon", "swim", SIDE, () -> {
            double[] top = fish(38, 13, 9, 0x3E5F6E, 0xF1F3F4, 0xC98A8E, 0, true);
            paint(E(0, 0, -3, 6, 8, 15), (x, y, z) -> Math.abs(y + 0.5) < 1.6 ? 0xE57F8C : 0);
            paint(E(0, 0, -3, 6, 8, 15), over(speck(c(0), 0x22343C, 0.08, 4), 2));
            return top;
        });
        d("tadpole", "swim", SIDE, () -> {
            fill(E(0, 0, -4, 6.2, 5.6, 7), gy(0x5D5A4A, 0x3A372C, -5, 5));
            fill(Lz(1, 18, sc(sp(1, 0.7, 0.45, 0.25), 2.2), sc(sp(1, 0.8, 0.6, 0.35), 3.2), sp(0, 0.4, -0.3, 0.2)), 0x4A4638);
            under(fan(1.4, v(0, 0, 2), v(0, 5.2, 9), v(0, 3.5, 17), v(0, 0, 19), v(0, -3.5, 17), v(0, -5, 9)), 0x9C977E);
            eyes(v(4, 2.2, -8.4), 1.6, v(0.7, 0.3, -0.7));
            line(v(-2, -1.2, -10.6), v(2, -1.2, -10.6), v(0, 0, -1), 0x1E1C16, 0.5);
            return v(0, 5.6, -4);
        });
        d("frog", "walk", SIDE, () -> frog(0x5DBB4C, 0xE7E39A, 0x3F8A35));
        d("tropical_fish", "swim", SIDE, () -> {
            double[] top = fish(30, 20, 8, 0xFF8A1F, 0xFFA040, 0xFF8A1F, 3, true);
            for (double[] b : new double[][]{{-9.5, 2.6}, {-1, 2.8}, {7, 2.2}}) {
                double z = b[0], w = b[1];
                paint(and(behind(z - 1), frontOf(z + w + 1)), (x, y, zz) -> zz < z || zz > z + w ? 0x1B1B1B : WHITE);
            }
            paint(behind(13.5), c(0x1B1B1B));
            return top;
        });
        d("turtle", "swim", SIDE, () -> turtle(0x4E7A3A, 0x2F4A22, 0x8BB07A, 0xE4DCA8, true));
    }

    // ================================================================ 2 Tide Pool
    static void tidePool() {
        d("barnacle", "hover", FRONT, () -> {
            int shell = 0xDCD3C2, seam = 0x9A9080, cir = 0xF09A70;
            double[][] cones = {{0, -7, 1, 7.2, 11}, {-7.5, -9, 4, 4.4, 6.5}, {7, -9.5, 3.5, 4.2, 6}, {1.5, -10, 8, 4, 5.5}};
            for (double[] q : cones) {
                double x = q[0], y = q[1], z = q[2], r = q[3], h = q[4];
                Sh cone = minus(L(1, y, y + h, sc(sp(1.0, 0.86, 0.66, 0.46), r), sc(sp(1.0, 0.86, 0.66, 0.46), r), k(x), k(z)),
                        L(1, y + h * 0.72, y + h + 1, k(r * 0.36), k(r * 0.36), k(x), k(z)));
                fill(cone, (px, py, pz) -> {
                    double a = Math.atan2(pz - z, px - x);
                    double m = ((a / Math.PI * 3) % 1 + 1) % 1;
                    return m < 0.14 ? seam : mix(sh(shell, 0.82), shell, clamp((py - y) / h, 0, 1));
                });
                for (int i = 0; i < 4; i++) {
                    double t = Math.toRadians(-60 + i * 40), dx = Math.sin(t), dz = -Math.cos(t);
                    double[] base = v(x, y + h * 0.8, z);
                    fill(tube(new double[][]{base, add(base, v(dx * 1.2, 2.6, dz * 1.2)), add(base, v(dx * 2.8, 4.2, dz * 2.8)), add(base, v(dx * 3.8, 3.4, dz * 3.8))},
                            0.75 * r / 7 + 0.4, 0.62), cir);
                }
            }
            eyes(v(2.9, -2.4, -3.9), 1.5, v(0.4, 0.1, -1));
            line(v(-1.3, -4.8, -5.6), v(1.3, -4.8, -5.6), v(0, 0, -1), 0x6A6050, 0.5);
            return v(0, 5, 1);
        });
        d("hermit_crab", "walk", SIDE, () -> {
            crab(20, 0xE0533D, 0xF6C7A0, 0xE8604A, 0);
            fill(E(0, 11.4, 5, 6, 7, 7), spiral(11.4, 5, 0xEAD3AE, 0x8E6A4C, 2.2, 0.28));
            return v(0, 18.4, 4);
        });
        d("starfish", "hover", FRONT, () -> {
            int skin = 0xF57C3A, bump = 0xFFC27A;
            Sh[] parts = new Sh[6];
            parts[0] = E(0, 0, 0, 5.5, 2.8, 5.5);
            for (int a = 0; a < 5; a++) {
                double t = Math.toRadians(90 + a * 72);
                parts[a + 1] = C(v(0, 0, 0), v(Math.cos(t) * 13, 0, Math.sin(t) * 13), 4.3, 1.4, 1, 0.62);
            }
            fill(R(U(parts), v(0, 0, 0), 0, -90, 0), speck(gy(sh(skin, 0.85), sh(skin, 1.08), -12, 12), bump, 0.12, 21));
            eyes(v(2, 2, -3), 1.5, v(0, 0, -1));
            line(v(-1.6, -1.4, -3), v(1.6, -1.4, -3), v(0, 0, -1), 0x7A2E12, 0.5);
            return v(0, 13, 0);
        });
        d("sea_urchin", "hover", FRONT, () -> {
            fill(ball(v(0, 0, 0), 7.4), mottle(0x5B2778, 0x7D3A9E, 2.4, 3));
            int n = 48;
            for (int i = 0; i < n; i++) {
                double yy = 1 - 2 * (i + 0.5) / n, rr = Math.sqrt(1 - yy * yy), ph = i * 2.399963;
                double[] dir = v(Math.cos(ph) * rr, yy, Math.sin(ph) * rr);
                if (dir[2] < -0.62 && Math.abs(dir[1]) < 0.55) continue;
                under(C(mul(dir, 6.8), mul(dir, 13.2), 0.95, 0.4), (x, y, z) -> mix(0x8E4FC0, 0xE6CCFF, clamp((Math.sqrt(x * x + y * y + z * z) - 9) / 4, 0, 1)));
            }
            eyes(v(2.4, 1.2, -7.4), 1.7, v(0.3, 0.1, -1));
            line(v(-1.4, -2, -7.4), v(1.4, -2, -7.4), v(0, 0, -1), 0x2A0E3A, 0.5);
            return v(0, 7.4, 0);
        });
        d("anemone", "hover", FRONT, () -> {
            int col = 0x2BB39A, ten = 0xFF6FA8, tip = 0xFFD1E6;
            fill(Ly(-12, 0, sp(5.5, 4.4, 4.2, 4.8, 5.6), sp(5.5, 4.4, 4.2, 4.8, 5.6), k(0)), gy(sh(col, 0.75), col, -12, 0));
            fill(E(0, -12, 0, 6.6, 1.2, 6.6), sh(col, 0.6));
            fill(E(0, 0.5, 0, 6.8, 1.6, 6.8), 0xFF9CC2);
            for (int ring = 0; ring < 2; ring++) {
                int n = ring == 0 ? 14 : 8;
                double rr = ring == 0 ? 5.6 : 3.0, len = ring == 0 ? 1.0 : 0.75;
                for (int i = 0; i < n; i++) {
                    double t = 2 * Math.PI * (i + ring * 0.5) / n, cx = Math.cos(t), cz = Math.sin(t);
                    fill(tube(new double[][]{v(cx * rr, 1, cz * rr), v(cx * (rr + 2.5 * len), 5 * len + 1, cz * (rr + 2.5 * len)), v(cx * (rr + 3.5 * len), 9 * len + 1, cz * (rr + 3.5 * len)),
                            v(cx * (rr + 2.5 * len), 11.5 * len + 1, cz * (rr + 2.5 * len))}, 1.25, 0.65), (x, y, z) -> mix(ten, tip, clamp((y - 6) / 6, 0, 1)));
                }
            }
            eyes(v(2, -4, -5), 1.5, v(0.3, 0, -1));
            line(v(-1.3, -6.4, -4.6), v(1.3, -6.4, -4.6), v(0, 0, -1), 0x13594C, 0.5);
            return v(0, 12.5, 0);
        });
        d("octopus", "hover", FRONT, () -> octo(8.5, 0xE5674E, 0xB9442F, 0xFFC9B5, 1.0, false));
    }

    // ================================================================ 3 Kelp Forest
    static void kelp() {
        d("squid", "swim", FRONT, () -> squid(1.0, 0x6F8FB8, 0x8FB0D6, 0x5A7AA4));
        d("pufferfish", "hover", SIDE, () -> {
            fill(E(0, 0, 0, 7.6, 7.2, 8.4), cs(0xF2C230, 0xFFF4C8, -2.5));
            paint(above(0.5), spots(c(0), 0x8C6A1E, 1.7, 0.66, 5));
            int n = 34;
            for (int i = 0; i < n; i++) {
                double yy = 1 - 2 * (i + 0.5) / n, rr = Math.sqrt(1 - yy * yy), ph = i * 2.399963;
                double[] dir = v(Math.cos(ph) * rr, yy, Math.sin(ph) * rr);
                if (dir[2] < -0.75) continue;
                under(C(mul(dir, 6.6), v(dir[0] * 10.2, dir[1] * 9.8, dir[2] * 10.8), 0.85, 0.4), 0xF6E3A0);
            }
            under(fan(1.4, v(0, 0, 7.5), v(0, 3.4, 11.5), v(0, 0, 10.5), v(0, -3.4, 11.5)), 0xE8B43A);
            fill(flap(v(7.4, -1, -1), 2.4, 1.6, 0.9, 30, 10), 0xE8B43A);
            eyes(v(4.4, 2.4, -6.2), 1.8, v(0.75, 0.2, -0.7));
            mark(v(0, -1.2, -8.6), v(0, 0, -1), 1.0, 0x5A3A10);
            return v(0, 7.2, -1);
        });
        d("kelp_sprite", "hover", FRONT, () -> {
            int kelp = 0x5D7F1F, light = 0x8DB23A;
            fill(E(0, -1, 0, 5.4, 6.6, 4.6), gy(sh(kelp, 0.8), light, -7, 5));
            double[][] blades = {{0, 4, 0.5, 0, 1}, {3.2, 3, 1, 32, 0.85}, {-3.2, 3, 1, -32, 0.85}, {1.8, 1.5, 2.6, 14, 0.7}, {-1.8, 1.5, 2.6, -14, 0.7}};
            for (double[] bl : blades) {
                double x = bl[0], y = bl[1], z = bl[2], roll = bl[3], L = bl[4];
                fill(R(ribbon(new double[][]{v(x, y, z), v(x + 1.2, y + 5 * L, z + 0.4), v(x - 0.8, y + 10 * L, z + 1), v(x + 0.8, y + 14 * L, z + 0.6)}, 2.2, 0.7, v(1, 0, 0), 1.4),
                        v(x, y, z), 0, 0, -roll), gy(kelp, light, y, y + 14 * L));
            }
            fill(M(ribbon(new double[][]{v(4.6, -1, -0.5), v(8, 0.5, -1), v(10, -0.8, -1.2)}, 1.4, 0.6, v(0, 1, 0), 1.4)), kelp);
            glow = true;
            eyes(v(2, 0, -4.4), 1.5, v(0.3, 0, -1), 0xE8FF7A, WHITE);
            glow = false;
            line(v(-1.2, -2.8, -4.4), v(1.2, -2.8, -4.4), v(0, 0, -1), 0x2E4210, 0.5);
            return v(0, 18, 1);
        });
        d("sea_pickle", "hover", FRONT, () -> {
            int skin = 0x6B8A2C, dark = 0x4C6420;
            double[][] pk = {{0, -9, 0, 4.4, 13}, {-6.5, -10, 2.5, 3.2, 8}, {6, -10, 2, 3, 7}};
            for (double[] q : pk) {
                double x = q[0], y = q[1], z = q[2], r = q[3], h = q[4];
                fill(C(v(x, y + r, z), v(x, y + h - r * 0.6, z), r, r * 0.92), speck(gy(dark, skin, y, y + h), sh(skin, 0.72), 0.12, 31));
                glow = true;
                fill(E(x, y + h - r * 0.5 + 0.8, z, r * 0.62, r * 0.6, r * 0.62), 0xD8F870);
                glow = false;
            }
            fill(E(0, -10, 2, 9.5, 1.4, 5.5), 0x4E5E3A);
            eyes(v(1.8, -1, -4.4), 1.4, v(0.3, 0, -1));
            line(v(-1.2, -3.4, -4.4), v(1.2, -3.4, -4.4), v(0, 0, -1), 0x2E3A12, 0.5);
            return v(0, 6, 0);
        });
        d("glow_squid", "swim", FRONT, () -> {
            double[] t = squid(1.0, 0x0E6E70, 0x18A3A0, 0x0B5C5E);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), 0x7CFFE6, 0.06, 41));
            glow = false;
            return t;
        });
        d("axolotl", "swim", SIDE, () -> {
            int pink = 0xF7A8C4, gill = 0xE0466E;
            fill(Lz(-5, 14, sc(sp(1, 0.95, 0.7, 0.45, 0.2), 4.6), sc(sp(1, 0.95, 0.75, 0.5, 0.25), 3.8), sp(0, 0, 0.3, 0.6, 0.8)), cs(pink, 0xFFD3E2, -1));
            fill(E(0, 0.6, -8.5, 6.4, 4.2, 5.6), cs(pink, 0xFFD3E2, -0.5));
            under(fan(1.4, v(0, 2, -2), v(0, 6, 6), v(0, 4.5, 16), v(0, 1, 19), v(0, -1, 16), v(0, -3, 8)), 0xF9C3D6);
            for (int i = 0; i < 3; i++) {
                double y = 2.6 + i * 1.6 - 1.2, z = -6.5 + i * 0.6;
                fill(M(tube(new double[][]{v(5, y, z), v(8, y + 1.6 - i * 1.4, z + 1.5), v(10.4, y + 2.4 - i * 2.4, z + 2.8)}, 0.95, 0.65)), gill);
            }
            for (double z : new double[]{-3, 8}) fill(M(C(v(4, -2, z), v(6.2, -4.6, z - 1), 1.1, 0.9)), pink);
            eyes(v(4.6, 2.2, -12.4), 1.3, v(0.6, 0.3, -1));
            line(v(-3.2, -0.6, -14), v(3.2, -0.6, -14), v(0, 0, -1), 0x8E3A55, 0.5);
            return v(0, 4.8, -8.5);
        });
    }

    // ================================================================ 4 Seagrass Meadow
    static void seagrass() {
        d("grass_shrimp", "swim", SIDE, () -> shrimp(1.0, 0x9CCB86, 0x6E9E5E, 0x7FAE6A));
        d("pipefish", "swim", SIDE, () -> {
            int body = 0x8FA63A, ring = 0x5E7024, belly = 0xE2E8A8;
            fill(Lz(-17, 20, sc(sp(0.8, 1.0, 1.0, 0.9, 0.7, 0.45, 0.3), 2.8), sc(sp(0.9, 1.0, 1.0, 0.9, 0.7, 0.45, 0.3), 3.2), k(0)), bands(cs(body, belly, -1), ring, 2, -17, 3, 1));
            fill(E(0, 0.6, -18.5, 2.6, 3.0, 3.4), cs(body, belly, -0.5));
            fill(C(v(0, 0.2, -21), v(0, 0.4, -26.5), 1.3, 1.0), body);
            under(E(0, 0, 22.4, 0.9, 2.8, 2.6), 0xB8C860);
            under(fan(1.4, v(0, 2.6, -4), v(0, 5.4, -1), v(0, 5.2, 3), v(0, 2.4, 4)), 0xC8D870);
            eyes(v(1.8, 1.4, -19), 1.3, v(1, 0.2, -0.2));
            return v(0, 3.6, -18.5);
        });
        d("seahorse", "hover", SIDE, () -> {
            int skin = 0xF5A623, dark = 0xC77A12, light = 0xFFD27A;
            double[][] spine = {v(0, 9, 0.5), v(0, 6, 1.8), v(0, 1.5, 0.5), v(0, -3.5, 0.2), v(0, -7.5, 1.0), v(0, -10, -1.2), v(0, -9.4, -4.2), v(0, -7, -5)};
            fill(tube(spine, 3.4, 0.9), bands(c(skin), dark, 1, -12, 2.4, 0.8));
            fill(E(0, 1.6, -1.2, 3.6, 5.6, 4.0), bands(c(skin), dark, 1, -12, 2.4, 0.8));
            paint(frontOf(-2.4), (x, y, z) -> y < 7 ? light : 0);
            fill(E(0, 11, -0.8, 3.0, 3.0, 3.6), skin);
            fill(C(v(0, 10.4, -3.4), v(0, 9.6, -8.6), 1.5, 1.2), skin);
            fill(C(v(0, 13.2, 0), v(0, 15.2, 0.6), 1.2, 0.65), dark);
            under(fan(1.4, v(0, 2, 3.4), v(0, 4.6, 6.4), v(0, 0.5, 6.8), v(0, -1.5, 4)), light);
            eyes(v(2.2, 11.6, -1.5), 1.4, v(1, 0.2, -0.3));
            return v(0, 14, 0);
        });
        d("cuttlefish", "swim", SIDE, () -> {
            int skin = 0x9A6B4A, stripe = 0x5E3A26, belly = 0xE8D5C0, skirt = 0xC9A07A;
            fill(E(0, -0.6, 2, 7.6, 1.0, 12), skirt);
            fill(Lz(-9, 14, sc(sp(0.8, 1.0, 0.95, 0.7, 0.3), 6.0), sc(sp(0.8, 1.0, 0.95, 0.7, 0.3), 4.4), k(0.5)), cs(skin, belly, -0.5));
            paint(above(1.5), (x, y, z) -> ((z + 0.8 * Math.sin(x * 0.9)) % 3 + 3) % 3 < 1 ? stripe : 0);
            fill(E(0, 0.4, -10.6, 4.4, 3.8, 3.6), cs(skin, belly, 0));
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(-60 + i * 24), dx = Math.sin(a) * 2.6, dy = Math.cos(a) * 1.0 - 0.6;
                fill(tube(new double[][]{v(dx * 0.7, dy, -12.5), v(dx, dy - 0.4, -16), v(dx * 1.1, dy - 1.2, -18.5)}, 1.2, 0.62), sh(skin, 1.1));
            }
            for (int s = -1; s <= 1; s += 2) {
                mark(v(s * 4, 1.4, -10.6), v(s, 0.2, 0), 1.8, 0xE8C04A);
                line(v(s * 4.2, 1.4, -11.8), v(s * 4.2, 1.4, -9.4), v(s, 0, 0), EYE, 0.5);
            }
            return v(0, 5, -4);
        });
        d("dugong", "swim", SIDE, () -> {
            int skin = 0x9C928A;
            double[] t = whale(38, 13, 13, skin, 0xC9C0B6, -2.5, true, 0);
            fill(E(0, -2.8, -18.4, 3.6, 3.0, 2.6), sh(skin, 1.08));
            paint(E(0, -3, -19, 3.8, 3.2, 2.8), speck(c(0), sh(skin, 0.7), 0.25, 61));
            return t;
        });
        d("manatee", "swim", SIDE, () -> {
            int skin = 0x7E8A88;
            double[] t = whale(40, 16, 16, skin, 0xA7B0AC, -3.5, false, 0);
            fill(E(0, -2.6, -19.2, 4.6, 3.8, 3.2), sh(skin, 1.06));
            paint(E(0, -2.6, -19.5, 4.8, 4, 3.4), speck(c(0), sh(skin, 0.6), 0.22, 62));
            for (double z : new double[]{-6, -2, 2}) line2(v(7.6, 5, z), v(7.6, 1, z + 1), sh(skin, 0.82));
            return t;
        });
    }

    // ================================================================ 5 Coral Reef
    static void coral() {
        d("tube_critter", "hover", FRONT, () -> {
            int tube = 0xE8E2D6, ringC = 0xC9BFAE, head = 0xFF7043;
            fill(minus(Ly(-14, 2, k(3.8), k(3.8), k(0)), Ly(-2, 3, k(2.6), k(2.6), k(0))), bands(c(tube), ringC, 1, -14, 3, 0.9));
            fill(E(0, 3.6, 0, 3.2, 3.6, 3.2), gy(sh(head, 0.85), head, 1, 6));
            for (int sd = -1; sd <= 1; sd += 2) {
                for (int i = 0; i < 16; i++) {
                    double f = i / 15.0, a = i * 1.1 + (sd > 0 ? 0 : Math.PI);
                    double rr = 3.2 * (1 - f) + 0.6;
                    fill(ball(v(sd * 2.4 + Math.cos(a) * rr, 6.5 + f * 9, Math.sin(a) * rr), 1.15), sd < 0 ? 0x29B6F6 : 0xFFCA28);
                }
            }
            eyes(v(1.4, 4.0, -3.0), 1.3, v(0.3, 0, -1));
            mark(v(0, 2.4, -3.2), v(0, 0, -1), 0.6, 0x5A1A0A);
            return v(0, 16, 0);
        });
        d("brain_blob", "hover", FRONT, () -> {
            int skin = 0xF4A7A0, groove = 0xB8645E;
            fill(E(0, 0, 0, 8.8, 8.2, 8.4), (x, y, z) -> Math.abs(noise(x / 2.4, y / 2.4, z / 2.4, 9) - 0.5) < 0.05 ? groove : mix(skin, sh(skin, 1.1), clamp(y / 8, 0, 1)));
            fill(M(E(4.2, -7.8, -1, 2.2, 1.4, 2.6)), sh(skin, 0.85));
            eyes(v(2.8, 1.2, -8.2), 2.0, v(0.3, 0.1, -1));
            line(v(-1.8, -2.6, -8.2), v(1.8, -2.6, -8.2), v(0, 0, -1), 0x6A2A26, 0.5);
            mark(v(-2.4, -2.0, -8.0), v(-0.2, 0, -1), 0.5, 0x6A2A26);
            mark(v(2.4, -2.0, -8.0), v(0.2, 0, -1), 0.5, 0x6A2A26);
            return v(0, 8.2, 0);
        });
        d("bubble_buddy", "hover", FRONT, () -> {
            int b0 = 0x8FDCFF, b1 = 0xD8F6FF;
            fill(ball(v(0, 0, 0), 8.4), (x, y, z) -> mix(b0, b1, clamp((y - x * 0.4) / 10 + 0.4, 0, 1)));
            mark(v(-4.2, 4.6, -5.6), v(-0.5, 0.5, -0.7), 1.6, WHITE);
            mark(v(-1.6, 6.4, -5.0), v(-0.2, 0.6, -0.7), 0.7, WHITE);
            for (double[] q : new double[][]{{9.4, 6.4, 2, 2.2}, {11.2, -1, 1, 1.4}, {-10, -4, 2.5, 1.8}, {-7.5, 8.6, 3, 1.3}, {6, -9, 2, 1.5}}) {
                fill(ball(v(q[0], q[1], q[2]), q[3]), b1);
            }
            eyes(v(2.8, 1, -8), 1.8, v(0.3, 0.1, -1));
            line(v(-1.6, -2.4, -8), v(1.6, -2.4, -8), v(0, 0, -1), 0x2A6A8A, 0.5);
            return v(0, 8.4, 0);
        });
        d("fire_fan", "hover", FRONT, () -> {
            int red = 0xE53935, vein = 0xFF8A50, stem = 0x8E2A1E;
            double[][] pts = new double[11][];
            pts[0] = v(0, -8, 0);
            for (int i = 0; i < 10; i++) {
                double a = Math.toRadians(15 + i * 150 / 9.0);
                pts[i + 1] = v(Math.cos(a) * 13, -6 + Math.sin(a) * 15, 0);
            }
            fill(fan(2.4, pts), cells(c(red), vein, 2.6, 0.7, 17, 0.1));
            fill(C(v(0, -8, 0), v(0, -13, 0.5), 1.6, 2), stem);
            fill(E(0, -13.4, 0.5, 4.5, 1.2, 3.5), sh(stem, 0.8));
            eyes(v(2.2, -1, -1.2), 1.5, v(0, 0, -1));
            line(v(-1.4, -3.6, -1.2), v(1.4, -3.6, -1.2), v(0, 0, -1), 0x5A0E0A, 0.5);
            return v(0, 9, 0);
        });
        d("horn_snail", "walk", SIDE, () -> snail(0xD9C2A6, 0xF0E0C8, 1,
                (x, y, z) -> ((y * 0.8 + Math.atan2(z - 2, x) * 1.6) % 3 + 3) % 3 < 1.1 ? 0xC9743A : 0xF2E1C4, 0xF7A08A));
        d("reef_dolphin", "swim", SIDE, () -> {
            int back = 0x26C6DA, belly = 0xFFE0EC;
            double[] t = whale(36, 12, 11, back, belly, -1.5, true, 5.5);
            fill(C(v(0, -1.8, -17), v(0, -2.0, -22.5), 2.0, 1.6), cs(back, belly, -2));
            line2(v(1.4, -2.6, -22), v(3.4, -2.2, -15), 0x1A6A78);
            paint(B(-30, -30, -30, 30, 30, 30), over(spots(c(0), 0xFF8FB8, 1.8, 0.72, 23), 0.5));
            mark(v(4.6, -1.6, -13.4), v(1, -0.2, -0.3), 1.0, 0xFF9EC4);
            mark(v(-4.6, -1.6, -13.4), v(-1, -0.2, -0.3), 1.0, 0xFF9EC4);
            return t;
        });
    }

    // ================================================================ 6 Pearl Bed
    static void pearl() {
        d("oyster", "hover", FRONT, () -> {
            double[] t = clam(22, cells(mottle(0x8C8478, 0xB8AE9E, 2, 5), 0x6A6258, 2.2, 0.5, 6, 0.2), 0xEDE7F6, 0xE8D9C8, 38);
            glow = true;
            fill(ball(v(0, 6.8, 0.5), 2.4), 0xFFFFFF);
            glow = false;
            eyes(v(2.4, 5.6, -7.6), 1.4, v(0.2, 0.3, -1));
            return t;
        });
        d("giant_clam", "hover", FRONT, () -> {
            Pt ridges = (x, y, z) -> {
                double a = Math.atan2(x, -(z - 10));
                return ((a * 9 / Math.PI) % 1 + 1) % 1 < 0.35 ? 0xC9C2B0 : 0xEDE8DA;
            };
            double[] t = clam(26, ridges, 0xF0ECE4, 0x5E4BC4, 26);
            glow = true;
            paint(and(E(0, 4.9, 0, 12, 2.2, 10), above(4.5)), speck(c(0), 0x40E0FF, 0.14, 7));
            glow = false;
            eyes(v(2.6, 6.2, -8.8), 1.5, v(0.2, 0.4, -1));
            line(v(-1.4, 5.8, -9.2), v(1.4, 5.8, -9.2), v(0, 0.3, -1), 0x2A1A6A, 0.5);
            return t;
        });
        d("pearl_snail", "walk", SIDE, () -> snail(0xB7C3D6, 0xE0E6F0, 0, (x, y, z) -> {
            double a = Math.atan2(y - 10.5, z - 2.5), rr = Math.max(0.4, Math.hypot(y - 10.5, z - 2.5));
            double s = a / (2 * Math.PI) + Math.log(rr) / Math.log(2.0);
            s -= Math.floor(s);
            if (s < 0.12) return 0xFFFFFF;
            return mix(mix(0xF8D8EC, 0xD8D0F8, (Math.sin(a * 2 + y * 0.3) + 1) / 2), 0xD8F4EC, clamp((rr - 4) / 6, 0, 1) * 0.5);
        }, 0xF8E8F0));
        d("nacre_crab", "walk", SIDE, () -> {
            double[] t = crab(20, 0xF2E4EC, 0xFFFFFF, 0xEBD3E6, 0);
            paint(B(-30, -30, -30, 30, 30, 30), (x, y, z) -> mix(0xF8D8EC, 0xD8E6FA, (Math.sin(x * 0.5 + z * 0.4 + y * 0.3) + 1) / 2));
            return t;
        });
        d("pearl_diver", "walk", FRONT, () -> {
            int suit = 0x6D7F8C, brass = 0xD9A441;
            chibi(0xF2C9A0, suit, suit, 0x3A3A3A, 0x6D4C2E, true);
            fill(minus(minus(E(0, 16.6, 0, 6.7, 6.3, 6.1), E(0, 16.6, 0, 5.75, 5.35, 5.15)), C(v(0, 16.2, -9), v(0, 16.2, -2), 3.4)), brass);
            fill(minus(L(2, -6.6, -5.0, k(4.3), k(4.3), k(0), k(16.2)), L(2, -7, -4.8, k(3.4), k(3.4), k(0), k(16.2))), sh(brass, 0.8));
            fill(C(v(0, 22.4, 0.5), v(0, 23.6, 0.8), 1.4), sh(brass, 0.85));
            fill(E(0, 12, 0, 5.2, 1.4, 4.2), brass);
            for (double a : new double[]{30, 150, 210, 330}) {
                double r = Math.toRadians(a);
                fill(ball(v(Math.cos(r) * 3.8, 16.2 + Math.sin(r) * 3.8, -6.2), 0.7), sh(brass, 0.6));
            }
            glow = true;
            fill(ball(v(5.8, 7.4, -2.6), 1.8), 0xFFFFFF);
            glow = false;
            return v(0, 23.6, 0.5);
        });
        d("pearl_eel", "swim", SIDE, () -> {
            int body = 0xF3E6EE, belly = 0xFFFFFF;
            double[][] p = {v(0, 2, -14), v(1.5, 1, -8), v(-2, 0, -1), v(2, -1, 6), v(-1.5, 0, 13), v(0, 1.5, 20)};
            serpent(p, 3.3, 1.0, pathCs(p, body, belly));
            ridge(p, 0.12, 1.0, 1.8, 3.3, 1.0, c(0xF8C8DC));
            eelHead(v(0, 2.4, -16.5), 1.05, body, belly, EYE, false);
            glow = true;
            for (double t = 0.18; t < 0.92; t += 0.09) {
                double[] q = along(p, t);
                double r = 3.3 + (1.0 - 3.3) * t;
                mark(add(q, v(r, 0.3, 0)), v(1, 0, 0), 0.6, 0xFFFFFF);
                mark(add(q, v(-r, 0.3, 0)), v(-1, 0, 0), 0.6, 0xFFFFFF);
            }
            glow = false;
            return v(0, 5.8, -16.5);
        });
    }

    // ================================================================ 7 Lagoon
    static void lagoon() {
        d("lily_frog", "hover", SIDE, () -> {
            frog(0x8BD94A, 0xF4F1B0, 0x5FA832);
            shift(0, 3, 0);
            fill(minus(E(0, 0.9, 0, 14, 1.0, 14), T(v(0, 0.9, 0), v(-3.5, 0.9, 16), v(3.5, 0.9, 16), 3)), gx(0x3E8E3A, 0x2E7030, 4, 14));
            paint(E(0, 1, 0, 14.2, 1.2, 14.2), (x, y, z) -> {
                double a = Math.atan2(x, z);
                return ((a / Math.PI * 5) % 1 + 1) % 1 < 0.08 ? 0x5CAA50 : 0;
            });
            double[] f = v(-9, 2.6, -6.5);
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(i * 60);
                double[] q = add(f, v(Math.cos(a) * 1.9, 0.4, Math.sin(a) * 1.9));
                fill(R(E(q, 1.7, 0.9, 1.0), q, -i * 60, 0, 25), 0xF48FB1);
            }
            fill(ball(add(f, v(0, 0.8, 0)), 1.1), 0xFFE082);
            return v(0, 18.5, -4);
        });
        d("duckling", "walk", SIDE, () -> {
            double[] t = bird(0.95, 0xFFE14D, 0xFFF3A0, 0xFFD23A, 0xF5C02A, 0xFF9A1F, 0xFF9A1F, false, 1);
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), 0xFFF0A0, 0.15, 9));
            return t;
        });
        d("otter", "walk", FRONT, () -> {
            int fur = 0x7A5234, cream = 0xE8D2B0, dark = 0x4A3020;
            fill(Ly(0.6, 13, sp(4.4, 5.6, 5.4, 4.2, 3.4), sp(4.0, 5.0, 4.8, 3.8, 3.2), k(0.4)), fur);
            paint(and(frontOf(-1.5), above(2)), cream);
            fill(tube(new double[][]{v(0, 2, 3.5), v(0, 0.9, 8), v(0, 0.9, 12)}, 2.2, 1.0), fur);
            fill(E(0, 15.4, -0.4, 4.6, 4.0, 4.2), fur);
            fill(E(0, 14.2, -3.9, 2.8, 1.9, 1.8), cream);
            fill(M(ball(v(3.6, 18.4, 0.4), 1.3)), dark);
            mark(v(0, 15.0, -5.8), v(0, 0.3, -1), 1.0, 0x2A1A12);
            eyes(v(1.9, 16.6, -3.6), 1.3, v(0.3, 0.1, -1));
            fill(M(tube(new double[][]{v(3.8, 10, -1.5), v(3.4, 7.6, -4.2), v(1.5, 7.4, -5)}, 1.3, 1.1)), fur);
            fill(R(E(0, 7.6, -5.6, 2.8, 2.4, 0.9), v(0, 7.6, -5.6), 0, 15, 0), (x, y, z) -> ((x + 10) % 1.4) < 0.5 ? 0xE09A80 : 0xF6C0A8);
            fill(M(E(2.6, 0.9, -3.2, 1.8, 1.0, 2.4)), dark);
            return v(0, 19.4, -0.4);
        });
        d("mud_crab", "walk", SIDE, () -> {
            double[] t = crab(22, 0x6E4A2A, 0xC9A57A, 0x5C3C1E, 0);
            paint(above(5), spots(c(0), 0x4A3018, 1.8, 0.68, 7));
            return t;
        });
        d("flamingo", "walk", SIDE, () -> {
            int pink = 0xF48FB1, deep = 0xEC5F8C, legC = 0xE57399;
            double y = 10;
            fill(R(E(0, y, 2, 4.4, 4.0, 6.6), v(0, y, 2), 0, -10, 0), cs(pink, sh(pink, 1.1), y - 1.5));
            fill(M(E(3.6, y + 0.6, 3, 1.4, 3.0, 5.8)), (x, yy, z) -> z > 7 ? 0x2A2A2A : deep);
            fill(tube(new double[][]{v(0, y + 2, -3.5), v(0, y + 5.5, -5.5), v(0, y + 8.5, -3), v(0, y + 11.5, -2.5), v(0, y + 12.6, -5)}, 1.6, 1.3), pink);
            double[] h = v(0, y + 12.8, -6);
            fill(ball(h, 2.4), pink);
            fill(tube(new double[][]{add(h, v(0, 0, -2)), add(h, v(0, -0.8, -4.5)), add(h, v(0, -2.8, -5.4))}, 1.3, 0.65), (x, yy, z) -> yy < h[1] - 1.2 ? 0x2A2A2A : 0xF2E6E6);
            eyes(add(h, v(1.9, 0.6, -0.6)), 1.3, v(1, 0.2, -0.4));
            fill(C(v(1.2, y - 3, 2), v(1.2, 0.6, 2.2), 0.7), legC);
            fill(tube(new double[][]{v(-1.2, y - 3, 2), v(-1.2, y - 6.5, 3), v(-1.2, y - 4, 5.2)}, 0.7, 0.65), legC);
            fill(fan(1.4, v(1.2, 0.5, 2.2), v(2.8, 0.5, -0.8), v(-0.4, 0.5, -0.8)), legC);
            return add(h, v(0, 2.4, 0));
        });
        d("pelican", "fly", SIDE, () -> bird(1.0, 0xF5F5F0, 0xFFFFFF, 0xEDEDE6, 0x2E2E2E, 0xF6B04A, 0xF29A4A, true, 3));
    }

    // ================================================================ 8 Mangrove Swamp
    static void mangrove() {
        d("mudskipper", "walk", SIDE, () -> {
            int skin = 0x7A6A52, belly = 0xD8CDB4, spot = 0x6FB8E8;
            fill(Lz(-13, 12, sc(sp(0.8, 1.0, 0.9, 0.6, 0.3), 4.6), sc(sp(0.85, 1.0, 0.85, 0.55, 0.3), 4.0), sp(4.6, 4.2, 3.6, 3.0, 2.8)), cs(skin, belly, 3.2));
            under(fan(1.4, v(0, 2.8, 11), v(0, 6, 17), v(0, 2.5, 18), v(0, -0.5, 16)), sh(skin, 0.9));
            under(fan(1.4, v(0, 7.5, -4), v(0, 12.5, -1), v(0, 11.5, 4), v(0, 6.5, 5)), speck(c(sh(skin, 1.1)), spot, 0.2, 5));
            fill(M(tube(new double[][]{v(3.6, 3, -6), v(5.5, 1.8, -8), v(6, 0.7, -9.5)}, 1.3, 1.0)), sh(skin, 0.9));
            paint(B(-30, -30, -30, 30, 30, 30), over(speck(c(0), spot, 0.06, 9), 3));
            for (int s = -1; s <= 1; s += 2) {
                fill(ball(v(s * 2, 8.4, -9.5), 2.0), skin);
                eyeBall(v(s * 2.3, 9.3, -10.3), 1.3, v(0.3 * s, 0.3, -1));
            }
            line(v(-2.6, 3.6, -13.4), v(2.6, 3.6, -13.4), v(0, 0, -1), 0x3A3022, 0.5);
            return v(0, 10.5, -9);
        });
        d("fiddler_crab", "walk", SIDE, () -> crab(18, 0x2E5E9A, 0xE8E0D0, 0xF28C28, 1));
        d("archerfish", "swim", SIDE, () -> {
            double[] t = fish(32, 14, 8, 0xC9D2C4, 0xF4F6F0, 0xD8C870, 0, true);
            for (double z : new double[]{-8, -2, 4, 9}) paint(and(E(0, 4.6, z, 6, 3.4, 1.9), above(1.2)), 0x222222);
            return t;
        });
        d("bog_turtle", "walk", SIDE, () -> {
            double[] t = turtle(0x4A3726, 0x261A10, 0x5C4A38, 0x3A2C20, false);
            mark(v(3.4, 6.8, -14), v(1, 0.2, 0), 1.5, 0xF28C28);
            mark(v(-3.4, 6.8, -14), v(-1, 0.2, 0), 1.5, 0xF28C28);
            return t;
        });
        d("swamp_witch", "walk", FRONT, () -> {
            int skin = 0x8BC34A, robe = 0x5E3A8C, hat = 0x2A2033;
            chibi(skin, robe, robe, hat, 0x3A2A1A, false);
            fill(Ly(0.4, 6, sp(5.2, 4.6, 4.0), sp(4.0, 3.6, 3.2), k(0)), (x, y, z) -> y < 1.6 ? 0x3E2266 : robe);
            fill(E(0, 21.2, 0.2, 8.2, 0.9, 7.8), hat);
            fill(tube(new double[][]{v(0, 21.6, 0.5), v(0, 24.4, 1.6), v(0, 26.2, 4.2), v(0, 26.6, 6.8)}, 4.4, 0.65), hat);
            fill(and(L(1, 21.8, 23.0, k(4.6), k(4.6), k(0), k(0.6)), above(21.8)), 0x7E57C2);
            fill(B(-1, 21.8, -4.8, 1, 23, -4.2), GOLD);
            fill(ball(v(0, 15.6, -5.4), 1.1), sh(skin, 0.85));
            glow = true;
            fill(ball(v(5.9, 7.2, -2.4), 1.7), 0x76FF03);
            glow = false;
            fill(C(v(5.9, 8.8, -2.4), v(5.9, 9.8, -2.4), 0.7), 0xD7CCC8);
            return v(0, 27, 2);
        });
        d("crocodile", "walk", SIDE, () -> {
            int skin = 0x4E7A3A, belly = 0xC9C98A, dark = 0x34552A;
            fill(Lz(-8, 26, sc(sp(1.0, 1.0, 0.85, 0.6, 0.4, 0.22, 0.1), 6.0), sc(sp(1.0, 0.95, 0.8, 0.6, 0.45, 0.3, 0.15), 3.6), sp(4.8, 4.6, 4.2, 3.8, 3.6, 3.4, 3.2)),
                    cells(cs(skin, belly, 3.8), dark, 2.2, 0.55, 19, 0.15));
            fill(Lz(-26, -6, sc(sp(0.45, 0.55, 0.6, 0.8, 1.0), 4.6), sc(sp(0.4, 0.45, 0.55, 0.8, 1.0), 2.8), sp(3.6, 3.7, 3.9, 4.4, 5)), cs(skin, belly, 3.6));
            for (int s = -1; s <= 1; s += 2) {
                fill(ball(v(s * 2.4, 7.4, -10), 1.7), skin);
                mark(v(s * 2.6, 7.9, -11.4), v(0.3 * s, 0.3, -1), 1.2, 0xE8D23A);
                line(v(s * 2.6, 8.6, -11.6), v(s * 2.6, 7.2, -11.6), v(0.3 * s, 0.3, -1), EYE, 0.5);
            }
            for (double z = -24; z <= -10; z += 2.2) {
                mark(v(3.0, 3.2, z), v(1, -0.2, 0), 0.5, WHITE);
                mark(v(-3.0, 3.2, z), v(-1, -0.2, 0), 0.5, WHITE);
            }
            line2(v(3.2, 3.6, -25), v(4.6, 3.8, -9), 0x1E2E16);
            for (double z = -6; z <= 23; z += 2.6) {
                double yy = 8.4 - (z + 6) * 0.16;
                fill(M(C(v(1.8, yy, z), v(1.8, yy + 1.1, z + 0.6), 0.8, 0.4)), dark);
            }
            for (double z : new double[]{-4, 8}) {
                fill(M(tube(new double[][]{v(5, 4, z), v(7.5, 2.6, z - 0.5), v(8, 0.8, z - 1.5)}, 1.6, 1.3)), skin);
                fill(M(E(8.2, 0.6, z - 2.4, 1.8, 0.7, 2.0)), sh(skin, 0.85));
            }
            return v(0, 8.6, -12);
        });
    }

    // ================================================================ 9 Shipwreck
    static void shipwreck() {
        d("ship_rat", "walk", SIDE, () -> {
            int fur = 0x8A8A8E, belly = 0xC8C8CC, pink = 0xF4A6B8, band = 0xD32F2F;
            fill(E(0, 6, 1.5, 4.8, 4.6, 7.4), cs(fur, belly, 4.5));
            fill(E(0, 8, -6.5, 3.8, 3.6, 4.2), cs(fur, belly, 7));
            fill(C(v(0, 7.2, -9), v(0, 6.6, -13), 2.6, 1.0), cs(fur, belly, 6.5));
            mark(v(0, 6.8, -14.2), v(0, 0, -1), 0.9, pink);
            for (int s = -1; s <= 1; s += 2) {
                fill(R(E(s * 2.9, 11.4, -5.6, 2.2, 2.4, 0.8), v(s * 2.9, 11.4, -5.6), 0, 0, s * 15), fur);
                mark(v(s * 2.9, 11.6, -7), v(0, 0, -1), 1.1, pink);
            }
            eyes(v(2.2, 9, -9.2), 1.3, v(0.6, 0.2, -1));
            for (double z : new double[]{-3, 5}) {
                fill(M(C(v(3, 3, z), v(3.2, 0.7, z - 0.4), 1.2, 1.0)), fur);
                fill(M(E(3.2, 0.5, z - 1.2, 1.2, 0.6, 1.6)), pink);
            }
            fill(tube(new double[][]{v(0, 4, 8.5), v(0, 2, 13), v(1.5, 1, 17), v(3, 2.5, 20)}, 1.0, 0.65), pink);
            paint(and(E(0, 8, -6.5, 4.1, 3.9, 4.5), B(-10, 9.4, -20, 10, 11.6, 10)), speck(c(band), WHITE, 0.08, 3));
            fill(ball(v(0, 9.8, -2.2), 1.2), band);
            fill(M(C(v(0.5, 9.6, -1.6), v(1.8, 8.0, -0.6), 0.75, 0.62)), band);
            return v(0, 12, -6.5);
        });
        d("pirate_parrot", "fly", SIDE, () -> {
            double[] t = bird(1.0, 0xE53935, 0xFF7043, 0x1E88E5, 0xFFD54F, 0xEDE6D6, 0x8D6E63, true, 2);
            double[] h = sub(t, v(0, 3.4, 0));
            fill(E(add(h, v(0, 2.8, 0.4)), 4.4, 1.0, 4.4), 0x1A1A1A);
            fill(E(add(h, v(0, 3.6, 0.4)), 2.8, 1.6, 2.8), 0x1A1A1A);
            fill(M(C(add(h, v(3.6, 3.0, -1.6)), add(h, v(4.4, 4.0, -3.0)), 1.0, 0.6)), 0x1A1A1A);
            mark(add(h, v(0, 3.6, -3)), v(0, 0, -1), 0.6, WHITE);
            mark(add(h, v(-2.2, 0.9, -1.4)), v(-1, 0.2, -0.6), 1.5, 0x1A1A1A);
            line(add(h, v(-1.4, 3.0, -2.6)), add(h, v(-3.4, -0.6, -0.6)), v(-1, 0.4, -0.6), 0x1A1A1A, 0.5);
            return add(t, v(0, 2.2, 0));
        });
        d("skeleton_mate", "walk", FRONT, () -> {
            int bone = 0xE8E4D6, dark = 0x2A2622, band = 0xC62828;
            fill(M(C(v(1.6, 1, 0), v(1.6, 5.2, 0), 0.85)), bone);
            fill(M(E(1.8, 0.8, -0.6, 1.4, 0.8, 2.0)), bone);
            fill(E(0, 5.6, 0, 2.8, 1.2, 1.8), bone);
            fill(C(v(0, 5.6, 0.8), v(0, 12, 0.8), 0.85), bone);
            fill(minus(E(0, 9.4, 0, 3.8, 3.0, 2.6), E(0, 9.4, 0, 3.0, 2.3, 1.9)), (x, y, z) -> ((y + 20) % 1.6) < 0.8 ? bone : 0);
            fill(M(C(v(3.6, 11.2, 0), v(4.8, 7, -0.6), 0.8)), bone);
            fill(M(ball(v(5.0, 6.4, -0.8), 1.1)), bone);
            fill(E(0, 16.4, 0, 5.2, 5.0, 4.8), bone);
            fill(E(0, 12.6, -0.8, 3.6, 1.6, 3.2), bone);
            mark(v(2, 16.4, -4.6), v(0.25, 0, -1), 1.7, dark);
            mark(v(-2, 16.4, -4.6), v(-0.25, 0, -1), 1.7, dark);
            glow = true;
            mark(v(2, 16.4, -4.6), v(0.25, 0, -1), 0.5, 0xFFD54F);
            mark(v(-2, 16.4, -4.6), v(-0.25, 0, -1), 0.5, 0xFFD54F);
            glow = false;
            mark(v(0, 14.4, -4.8), v(0, 0, -1), 0.7, dark);
            for (double x = -2; x <= 2; x += 1) mark(v(x, 12.4, -4), v(0, 0, -1), 0.5, (int) (x + 2) % 2 == 0 ? dark : bone);
            paint(and(E(0, 16.4, 0, 5.4, 5.2, 5.0), above(18.4)), speck(c(band), WHITE, 0.1, 4));
            fill(ball(v(0, 18.6, 4.6), 1.3), band);
            fill(C(v(0.4, 18.2, 5.2), v(1.4, 15.6, 6.2), 0.8, 0.62), band);
            fill(C(v(5.2, 6.6, -1.4), v(5.6, 13.6, -3.6), 0.8, 0.62), 0xCFD8DC);
            fill(E(5.2, 6.4, -1.2, 1.6, 0.6, 1.0), GOLD);
            return v(0, 21.4, 0);
        });
        d("drowned_sailor", "walk", FRONT, () -> {
            int skin = 0x5FA89A, navy = 0x1A2A5E;
            chibi(skin, WHITE, navy, 0x2A2A2A, 0x2A3A2A, true);
            paint(Ly(4.5, 12.2, k(4.6), k(3.4), k(0)), (x, y, z) -> ((y + 20) % 1.6) < 0.8 ? navy : 0);
            fill(L(1, 21, 22.6, k(4.6), k(4.6), k(0), k(0.3)), WHITE);
            fill(L(1, 20.6, 21.4, k(4.9), k(4.9), k(0), k(0.3)), navy);
            fill(E(0, 11.6, 1.2, 4.6, 1.0, 3.2), navy);
            for (int s = -1; s <= 1; s += 2) {
                glow = true;
                mark(v(s * 2.1, 16.4, -4.6), v(0.25 * s, 0, -1), 1.3, 0x64FFDA);
                glow = false;
                fill(tube(new double[][]{v(s * 3.6, 12, -0.6), v(s * 4.6, 10, -2.6), v(s * 4.4, 7.6, -3.2)}, 0.75, 0.62), 0x2E7D32);
            }
            return v(0, 22.6, 0.3);
        });
        d("ghost_captain", "hover", FRONT, () -> {
            int ghost = 0xB2EBF2, deep = 0x80DEEA, hat = 0x1E1E2A;
            glow = true;
            fill(tube(new double[][]{v(0, 7, 0), v(0, 3, 1), v(1.5, -1, 2.5), v(-0.5, -4, 4.5), v(1, -6, 6)}, 4.6, 0.8), gy(deep, ghost, -6, 6));
            fill(E(0, 9, 0, 4.6, 4, 3.6), ghost);
            fill(M(C(v(4.2, 10.5, 0), v(6.4, 8, -1.6), 1.3, 0.9)), ghost);
            fill(E(0, 15, 0, 5.4, 5, 4.8), ghost);
            glow = false;
            for (int s = -1; s <= 1; s += 2) {
                mark(v(s * 2, 15.4, -4.4), v(0.25 * s, 0, -1), 1.6, 0x0D2A30);
                glow = true;
                mark(v(s * 2, 15.4, -4.6), v(0.25 * s, 0, -1), 0.5, 0x18FFFF);
                glow = false;
            }
            mark(v(0, 12.4, -4.4), v(0, 0, -1), 0.9, 0x0D2A30);
            fill(E(0, 20.2, 0, 7.0, 2.2, 3.0), hat);
            fill(E(0, 21.2, 0, 4.2, 2.2, 2.6), hat);
            paint(and(E(0, 20.2, 0, 7.1, 2.3, 3.1), below(19.0)), GOLD);
            mark(v(0, 21, -3.2), v(0, 0, -1), 0.9, WHITE);
            return v(0, 23.4, 0);
        });
        d("treasure_mimic", "walk", FRONT, () -> {
            int wood = 0x8D5A2B, plank = 0x6B4220, inside = 0x2A0E12, tongue = 0xE0457B, tooth = 0xF8F4E8;
            Pt woodP = (x, y, z) -> Math.abs(x) > 7.5 && Math.abs(z) > 5 ? GOLD : (((y + 20) % 3) < 0.6 ? plank : wood);
            fill(B(-9, 0, -6.5, 9, 9, 6.5), woodP);
            cut(B(-7, 4.5, -4.5, 7, 9.5, 4.5));
            paint(B(-7.6, 4, -5.1, 7.6, 9.5, 5.1), inside);
            fill(E(0, 5.5, 0, 6.6, 1.6, 4.0), speck(c(GOLD), GOLD_D, 0.3, 5));
            double[] hinge = v(0, 9, 6.5);
            Sh lid = minus(U(B(-9, 9, -6.5, 9, 11.5, 6.5), and(L(0, -9, 9, k(6.5), k(3.2), k(0), k(11.5)), above(11.4))), B(-7, 9, -4.5, 7, 12.5, 4.5));
            fill(R(lid, hinge, 0, 55, 0), woodP);
            paint(R(B(-7.6, 9, -5.1, 7.6, 13, 5.1), hinge, 0, 55, 0), inside);
            for (double x = -6.5; x <= 6.6; x += 2.6) {
                fill(T(v(x - 1, 8.6, -5.6), v(x + 1, 8.6, -5.6), v(x, 10.6, -5.6), 1.4), tooth);
                fill(T(rp(v(x - 1, 9.4, -5.6), hinge, 0, 55, 0), rp(v(x + 1, 9.4, -5.6), hinge, 0, 55, 0), rp(v(x, 7.6, -5.6), hinge, 0, 55, 0), 1.4), tooth);
            }
            fill(tube(new double[][]{v(0, 6, 0), v(0, 9.5, -4), v(0, 9.2, -8), v(0, 6, -9.4)}, 2.2, 1.6, 1.4, 0.6), tongue);
            double[] n = rp(v(0, 0.2, -1), v(0, 0, 0), 0, 55, 0);
            for (int s = -1; s <= 1; s += 2) {
                double[] p = rp(v(s * 3.6, 10.8, -6.6), hinge, 0, 55, 0);
                mark(p, n, 1.9, 0xFFD54F);
                line(add(p, v(0, 0.9, 0)), sub(p, v(0, 0.9, 0)), n, EYE, 0.5);
            }
            return rp(v(0, 14.8, 0), hinge, 0, 55, 0);
        });
    }

    // ================================================================ 10 Open Ocean
    static void ocean() {
        d("seagull", "fly", SIDE, () -> {
            double[] t = bird(1.0, 0xF4F4F0, 0xFFFFFF, 0xB8C0C8, 0x2A2A2E, 0xF5C542, 0xF29A4A, true, 0);
            double[] h = sub(t, v(0, 3.4, 0));
            mark(add(h, v(1.0, -1.6, -5.6)), v(1, -0.3, 0), 0.6, 0xE53935);
            mark(add(h, v(-1.0, -1.6, -5.6)), v(-1, -0.3, 0), 0.6, 0xE53935);
            return t;
        });
        d("flying_fish", "fly", SIDE, () -> {
            double[] t = fish(30, 10, 8, 0x2C5AA0, 0xE8EEF6, 0x8AB8E8, 0, false);
            fill(M(fan(1.4, v(3.4, 1, -7), v(15, 3.5, -1), v(15.5, 3.5, 3.5), v(3.4, 0.5, 2))), (x, y, z) -> ((z * 1.3 + Math.abs(x) * 0.3) % 2.2 + 2.2) % 2.2 < 0.5 ? 0x6E9ED8 : 0xA8D0F4);
            return t;
        });
        d("manta_ray", "swim", HIGH, () -> {
            double[] t = ray(50, 30, 0x232836, 0xF2F2F2, true);
            paint(above(0.8), (x, y, z) -> Math.abs(x) > 5 && Math.abs(x) < 11 && z > -10 && z < -2 ? 0xDDE2E8 : 0);
            return t;
        });
        d("sea_lion", "walk", SIDE, () -> {
            int fur = 0x7A5A3E, light = 0xA88462, dark = 0x3A2A1E;
            fill(tube(new double[][]{v(0, 2.5, 9), v(0, 3.6, 4), v(0, 6.5, -1), v(0, 11, -3.5), v(0, 14.5, -4.2)}, 4.4, 2.8, 1.05, 1), gy(fur, light, 2, 16));
            fill(E(0, 16, -5.2, 3.2, 3.0, 3.6), fur);
            fill(E(0, 15.2, -8.2, 1.8, 1.4, 1.6), light);
            mark(v(0, 15.8, -9.8), v(0, 0.3, -1), 0.8, dark);
            paint(E(0, 15.2, -8.2, 2, 1.6, 1.8), speck(c(0), dark, 0.2, 3));
            eyes(v(1.9, 16.8, -7.6), 1.3, v(0.5, 0.2, -1));
            fill(M(tube(new double[][]{v(3.6, 7, -2), v(5.2, 3.5, -3), v(6.2, 0.8, -4)}, 1.6, 1.0, 0.6, 1)), sh(fur, 0.85));
            fill(M(fan(1.4, v(2, 1.6, 11.5), v(5, 0.5, 15), v(2.6, 0.5, 16))), sh(fur, 0.85));
            fill(ball(v(0, 21.4, -8.6), 3.2), (x, y, z) -> {
                double a = Math.atan2(z + 8.6, x);
                int i = (int) Math.floor((a + Math.PI) / (Math.PI / 3));
                return i % 3 == 0 ? 0xE53935 : i % 3 == 1 ? WHITE : 0x1E88E5;
            });
            return v(0, 19, -5.2);
        });
        d("orca", "swim", SIDE, () -> {
            double[] t = whale(40, 14, 12, 0x15151C, 0xF5F5F5, -2.5, true, 9);
            paint(M(E(4.8, 1.6, -11.5, 2.4, 1.6, 3.2)), WHITE);
            paint(above(5), (x, y, z) -> z > -2 && z < 4 ? 0x5A5A66 : 0);
            return t;
        });
        d("blue_whale", "swim", SIDE, () -> {
            double[] t = whale(50, 15, 14, 0x4A6A8C, 0xB8CCDA, -3, true, 2.5);
            paint(B(-30, -30, -30, 30, 30, 30), over(spots(c(0), 0x6C8CAA, 2, 0.66, 4), -1));
            for (double x = -3; x <= 3; x += 1.5) line(v(x, -7, -22), v(x, -7.4, -10), v(0, -1, 0), 0x8FA6BA, 0.5);
            return t;
        });
    }

    // ================================================================ 11 Hurricane Seas
    static void hurricane() {
        d("gale_gull", "fly", SIDE, () -> {
            double[] t = bird(1.0, 0x546E7A, 0x90A4AE, 0x37474F, 0x1C262B, 0xFFC107, 0xFFB300, true, 0);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), (x, y, z) -> Math.abs(x) > 4 && Math.abs((z - 0.4) - 1.4 * Math.abs((Math.abs(x) % 4) - 2)) < 0.6 ? 0xFFEB3B : 0);
            double[] h = sub(t, v(0, 3.4, 0));
            mark(add(h, v(2.2, 0.9, -1.4)), v(1, 0.2, -0.6), 1.3, 0xFFEB3B);
            mark(add(h, v(-2.2, 0.9, -1.4)), v(-1, 0.2, -0.6), 1.3, 0xFFEB3B);
            glow = false;
            return t;
        });
        d("hurricane_seas_thunder_eel", "swim", SIDE, () -> {
            int skin = 0x1A2440, belly = 0x3A4A70;
            double[][] p = {v(0, 2, -14), v(1.5, 0.5, -8), v(-2, -0.5, -1), v(2, 0.5, 6), v(-1.5, 0, 13), v(0, 1, 20)};
            serpent(p, 3.4, 1.0, pathCs(p, skin, belly));
            ridge(p, 0.15, 1.0, 1.8, 3.4, 1.0, c(0x2E3E66));
            eelHead(v(0, 2.4, -16.5), 1.05, skin, belly, 0xFFEB3B, true);
            glow = true;
            for (int i = 0; i < 12; i++) {
                double ta = 0.1 + i * 0.07, tb = ta + 0.07;
                double ra = 3.4 - 2.4 * ta, rb = 3.4 - 2.4 * tb;
                double ya = (i % 2 == 0 ? 0.9 : -0.9), yb = -ya;
                for (int s = -1; s <= 1; s += 2) {
                    line(add(along(p, ta), v(s * ra, ya * ra * 0.5, 0)), add(along(p, tb), v(s * rb, yb * rb * 0.5, 0)), v(s, 0, 0), 0xFFEB3B, 0.5);
                }
            }
            glow = false;
            return v(0, 5.6, -16.5);
        });
        d("hurricane_seas_squall_shark", "swim", SIDE, () -> {
            double[] t = shark(42, 13, 11, 0x4E6378, 0xE0E8EE, 0x40556A);
            paint(B(-30, -30, -30, 30, 30, 30), over((x, y, z) -> ((z + 1.5 * Math.sin(y * 0.8)) % 4.5 + 4.5) % 4.5 < 1.1 ? 0x2E3E4E : 0, 0));
            return t;
        });
        d("cyclone_ray", "swim", HIGH, () -> {
            double[] t = ray(44, 28, 0x2A8C8C, 0xE6F6F4, false);
            paint(above(0.6), (x, y, z) -> {
                double r = Math.hypot(x, z + 1), a = Math.atan2(z + 1, x);
                double s = a / (2 * Math.PI) * 2 + r / 6.0;
                s -= Math.floor(s);
                return s < 0.2 && r < 17 ? 0xF0FFFF : 0;
            });
            return t;
        });
        d("storm_whale", "swim", SIDE, () -> {
            double[] t = whale(46, 15, 14, 0x37474F, 0x90A4AE, -2.5, true, 3);
            for (double[] q : new double[][]{{0, 11, -6, 3.2}, {-2.8, 10.2, -4, 2.5}, {2.8, 10.2, -4.4, 2.7}, {0, 12.6, -3.4, 2.4}, {0.5, 10.4, -1.5, 2.3}}) {
                fill(ball(v(q[0], q[1], q[2]), q[3]), mix(0xECEFF1, 0xB0BEC5, clamp((12 - q[1]) / 3, 0, 1)));
            }
            glow = true;
            fill(fan(1.4, v(0.4, 8.4, -5.6), v(-1.2, 6.4, -6.6), v(0.2, 6.6, -6.4), v(-0.8, 4.6, -7.4), v(1.6, 7.0, -5.8)), 0xFFEB3B);
            mark(v(5.6, -0.3, -16.1), v(1, 0, -0.25), 1.3, 0x80D8FF);
            mark(v(-5.6, -0.3, -16.1), v(-1, 0, -0.25), 1.3, 0x80D8FF);
            glow = false;
            return t;
        });
        d("tempest_drake", "fly", SIDE, () -> {
            int skin = 0x3949AB, belly = 0x9FA8DA, wing = 0x5C6BC0, mem = 0x7986CB, horn = 0xE8EAF6, glowC = 0x80D8FF;
            double[][] p = {v(0, 3, -10), v(0, 1.5, -4), v(0, 0.5, 2), v(0, 1.5, 8), v(0, 0, 14), v(1.5, -2, 19), v(0, -1, 24)};
            serpent(p, 4.0, 0.9, pathCs(p, skin, belly));
            fill(tube(new double[][]{v(0, 3, -10), v(0, 6, -14), v(0, 7.5, -17)}, 3.0, 2.6), pathCs(new double[][]{v(0, 3, -10), v(0, 6, -14), v(0, 7.5, -17)}, skin, belly));
            dragonHead(v(0, 8.5, -19.5), 0.95, skin, belly, horn, glowC, true, true);
            for (int s = -1; s <= 1; s += 2) {
                fill(fan(1.4, v(s * 3, 4, -6), v(s * 10, 11, -4), v(s * 14, 13, -2), v(s * 20, 9, 3), v(s * 18, 4, 7), v(s * 3, 3, 2)), mem);
                fill(tube(new double[][]{v(s * 3, 4, -6), v(s * 10, 11, -4), v(s * 14, 13, -2)}, 1.0, 0.65), wing);
                fill(C(v(s * 10, 11, -4), v(s * 20, 9, 3), 0.8, 0.62), wing);
                fill(C(v(s * 10, 11, -4), v(s * 18, 4, 7), 0.7, 0.62), wing);
            }
            for (double z : new double[]{-4, 9}) fill(M(tube(new double[][]{v(3, -1.5, z), v(3.5, -4.5, z - 1), v(3.5, -6, z - 2)}, 1.4, 1.0)), skin);
            glow = true;
            spikes(p, 0.05, 0.9, 9, 2.4, 4.0, 0.9, glowC);
            glow = false;
            fill(fan(1.4, v(0, -1, 24), v(0, 3.5, 26.5), v(0, -1, 27), v(0, -5, 26.5)), wing);
            return v(0, 12.6, -18.5);
        });
    }

    // ================================================================ 12 Glacier Bay
    static void glacier() {
        d("krill", "swim", SIDE, () -> {
            double[] t = shrimp(0.85, 0xF28C7A, 0xD86A58, 0xE07060);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), 0x7FFFD4, 0.04, 3));
            glow = false;
            return t;
        });
        d("ice_fish", "swim", SIDE, () -> {
            double[] t = fish(36, 12, 8, 0xD4ECF4, 0xF6FCFF, 0xE6F4FA, 0, true);
            fill(C(v(0, -0.5, -17), v(0, -0.8, -23), 2.2, 1.5), cs(0xD4ECF4, 0xF6FCFF, -1));
            paint(B(-30, -30, -30, 30, 30, 30), (x, y, z) -> ((z + 30) % 2.4) < 0.5 && Math.abs(y) < 4 ? 0xB8DCEA : 0);
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), WHITE, 0.06, 4));
            return t;
        });
        d("glacier_bay_penguin", "walk", FRONT, () -> {
            int black = 0x1E2228, white = 0xF4F6F8, orange = 0xFF9800;
            fill(Ly(1, 17, sp(4.6, 5.8, 6.0, 5.4, 4.4, 2.6), sp(4.2, 5.2, 5.4, 4.8, 4.0, 2.4), k(0.3)), black);
            fill(E(0, 16.4, 0, 4.8, 4.6, 4.6), black);
            paint(and(frontOf(-1.6), below(14.2)), white);
            paint(E(0, 15.6, -3.6, 3.4, 2.4, 2.2), white);
            mark(v(4.2, 16, -1.2), v(1, 0, -0.3), 1.3, 0xFFD54F);
            mark(v(-4.2, 16, -1.2), v(-1, 0, -0.3), 1.3, 0xFFD54F);
            fill(C(v(0, 15.6, -4.4), v(0, 15, -7.2), 1.2, 0.62), orange);
            fill(M(R(E(5.8, 9.5, 0.5, 1.0, 4.6, 1.8), v(5.8, 9.5, 0.5), 0, 0, -14)), black);
            fill(M(E(2.2, 0.8, -1.6, 2.0, 0.8, 2.6)), orange);
            eyes(v(2.0, 17.4, -4.1), 1.3, v(0.3, 0.1, -1));
            return v(0, 21, 0);
        });
        d("glacier_bay_walrus", "walk", SIDE, () -> {
            int skin = 0xA0705A, light = 0xC99A80, tusk = 0xF8F2E0;
            fill(Lz(-10, 14, sc(sp(0.85, 1.0, 1.0, 0.85, 0.5), 8), sc(sp(0.9, 1.0, 0.95, 0.8, 0.45), 6.4), sp(7.4, 6.6, 6, 5, 3.5)), cs(skin, light, 4.5));
            fill(E(0, 10.2, -11.5, 5.2, 4.8, 4.6), skin);
            fill(M(E(1.9, 8.6, -15.2, 2.4, 2.2, 2.2)), light);
            paint(M(E(1.9, 8.6, -15.4, 2.5, 2.3, 2.3)), speck(c(0), 0x6A4A3A, 0.25, 4));
            fill(M(C(v(1.6, 7.2, -15.8), v(1.9, 1.4, -16.6), 0.95, 0.65)), tusk);
            eyes(v(3, 12.4, -14.6), 1.3, v(0.6, 0.3, -1));
            fill(M(fan(1.4, v(5.5, 3.5, -6), v(9.5, 0.6, -9), v(9.8, 0.6, -5.5))), sh(skin, 0.8));
            fill(M(fan(1.4, v(2.5, 1.5, 13), v(6, 0.6, 17), v(2.5, 0.6, 17.5))), sh(skin, 0.8));
            for (double z : new double[]{-4, 0, 4}) line2(v(7.8, 8, z), v(7.8, 4, z + 1), sh(skin, 0.85));
            return v(0, 15, -11.5);
        });
        d("glacier_bay_narwhal", "swim", SIDE, () -> {
            double[] t = whale(40, 13, 12, 0x8E9AA6, 0xE8EEF2, -1, true, 0);
            paint(B(-30, -30, -30, 30, 30, 30), over(spots(c(0), 0x5E6A76, 1.5, 0.62, 33), -2));
            fill(C(v(0, 0.6, -19.5), v(0, 2.4, -27.4), 1.0, 0.62), (x, y, z) -> ((z * 1.4 + Math.atan2(y - 1, x) * 1.0) % 2 + 2) % 2 < 0.7 ? 0xD8CCAA : 0xF4ECD8);
            return t;
        });
        d("polar_bear", "walk", SIDE, () -> {
            int fur = 0xF4F1E8, shade = 0xD8D2C4;
            fill(E(0, 9.5, 2, 7, 6.8, 11), cs(fur, shade, 6));
            fill(M(C(v(4.2, 6, -6), v(4.4, 1, -7), 2.4, 2.2)), fur);
            fill(M(C(v(4.4, 6, 9), v(4.4, 1, 9.5), 2.6, 2.3)), fur);
            fill(M(E(4.4, 0.9, -7.8, 2.4, 0.9, 2.8)), shade);
            fill(M(E(4.4, 0.9, 8.8, 2.5, 0.9, 2.8)), shade);
            fill(E(0, 12.4, -10.8, 4.6, 4.2, 4.6), fur);
            fill(E(0, 11.2, -14.6, 2.4, 2.0, 2.4), fur);
            mark(v(0, 12.0, -17.2), v(0, 0.3, -1), 1.0, 0x1A1A1E);
            fill(M(ball(v(3.2, 16.2, -9.6), 1.4)), fur);
            eyes(v(2.2, 13.8, -14.2), 1.3, v(0.4, 0.2, -1));
            fill(ball(v(0, 11, 13), 1.6), fur);
            return v(0, 16.6, -10.8);
        });
    }

    // ================================================================ 13 Hadal Trench
    static void hadal() {
        d("snailfish", "swim", SIDE, () -> {
            int skin = 0xF4C6D0, light = 0xFBE4EA;
            fill(E(0, 0, -7, 6, 5.6, 7.4), gy(skin, light, -5, 5));
            fill(Lz(-3, 20, sc(sp(1, 0.7, 0.45, 0.2), 4.2), sc(sp(1, 0.75, 0.5, 0.25), 4.6), sp(0, 0.2, 0.3, 0.4)), gy(skin, light, -5, 5));
            under(fan(1.4, v(0, 3, -2), v(0, 6, 6), v(0, 3, 18), v(0, 0, 22), v(0, -3, 18), v(0, -6, 6), v(0, -3, -2)), 0xF8D8E0);
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), 0xE8A8B8, 0.05, 6));
            eyes(v(3.6, 1.8, -12), 1.3, v(0.8, 0.2, -0.8));
            line(v(-2, -1.6, -14.2), v(2, -1.6, -14.2), v(0, 0, -1), 0xA0586A, 0.5);
            return v(0, 5.6, -7);
        });
        d("amphipod", "walk", SIDE, () -> {
            int body = 0xC9B8D8, gap = 0x8E7AA0;
            fill(and(Lz(-11, 11, sc(sp(0.7, 0.95, 1.0, 0.95, 0.7), 6.5), sc(sp(0.7, 0.95, 1.0, 0.95, 0.7), 4.2), k(4.6)), above(1.4)), bands(cs(body, sh(body, 1.1), 3), gap, 2, -11, 2.8, 0.6));
            for (double z = -8; z <= 8; z += 2.6) fill(M(tube(new double[][]{v(5, 2.4, z), v(7.2, 1.2, z - 0.4), v(7.6, 0.6, z - 0.8)}, 0.9, 0.65)), sh(body, 0.85));
            fill(M(tube(new double[][]{v(1.6, 4.6, -11), v(4.5, 6.5, -15), v(8, 5, -18)}, 0.75, 0.62)), sh(body, 0.85));
            fill(M(C(v(2, 3, 11), v(3.5, 2.5, 15), 0.85, 0.62)), sh(body, 0.85));
            eyes(v(3.5, 5.4, -10), 1.4, v(0.6, 0.3, -1));
            return v(0, 9, -6);
        });
        d("sea_pig", "walk", SIDE, () -> {
            int skin = 0xF6B8C8, light = 0xFCDCE4;
            fill(Lz(-11, 11, sc(sp(0.75, 1.0, 1.0, 0.9, 0.7), 5.2), sc(sp(0.75, 1.0, 1.0, 0.9, 0.7), 4.6), k(5.6)), gy(skin, light, 1, 10));
            for (double z = -8; z <= 8; z += 4) fill(M(C(v(3.6, 2.4, z), v(4.4, 0.6, z), 1.1, 0.9)), skin);
            for (double[] q : new double[][]{{1.5, 9.5, -6, 2.4, 14, -7.5}, {-1.5, 9.5, -6, -2.4, 14, -7.5}, {1.2, 9.6, -3, 1.8, 13.4, -2.6}, {-1.2, 9.6, -3, -1.8, 13.4, -2.6}}) {
                fill(C(v(q[0], q[1], q[2]), v(q[3], q[4], q[5]), 0.9, 0.65), skin);
            }
            eyes(v(2.2, 7, -11), 1.3, v(0.4, 0.1, -1));
            line(v(-1.2, 4.6, -11.2), v(1.2, 4.6, -11.2), v(0, 0, -1), 0xB0607A, 0.5);
            return v(0, 11, -5);
        });
        d("trench_crab", "walk", SIDE, () -> {
            int shell = 0x9A2A2A, legC = 0x7A1E1E;
            fill(E(0, 9.5, 0, 5.5, 4, 5.5), spots(cs(shell, 0xD08070, 8), 0x6A1414, 1.4, 0.66, 8));
            for (int i = 0; i < 7; i++) {
                double a = Math.toRadians(i * 52);
                double[] b = v(Math.cos(a) * 3.4, 12.6, Math.sin(a) * 3.4);
                fill(C(b, add(b, v(0, 1.8, 0)), 0.8, 0.3), shell);
            }
            for (double z : new double[]{-3, -1, 1, 3}) fill(M(tube(new double[][]{v(4.5, 9, z), v(11, 13, z * 1.6), v(15, 0.8, z * 2.2)}, 1.0, 0.7)), legC);
            fill(M(tube(new double[][]{v(2.8, 8.4, -4.5), v(4, 8, -8), v(3, 7, -9.5)}, 0.95, 0.85)), shell);
            for (int s = -1; s <= 1; s += 2) {
                fill(C(v(s * 1.6, 11.6, -4.4), v(s * 2, 13.6, -4.8), 0.7), shell);
                eyeBall(v(s * 2, 14.2, -5), 1.2, v(0.2 * s, 0.2, -1));
            }
            return v(0, 15, 0);
        });
        d("dumbo_octopus", "hover", FRONT, () -> {
            int skin = 0xF29A6A, light = 0xF8C4A0;
            fill(E(0, 3, 0.5, 7, 7.5, 7), gy(skin, light, -2, 10));
            fill(M(R(E(v(7.4, 7.5, 1), 1.0, 3.4, 2.6), v(7.4, 7.5, 1), 0, 0, -30)), sh(skin, 0.92));
            fill(minus(and(E(0, -2.5, 0.5, 9.5, 3.5, 9.5), below(-1.5)), E(0, -5.5, 0.5, 8, 3.5, 8)), skin);
            for (int a = 0; a < 8; a++) {
                double t = Math.toRadians(a * 45 + 22.5);
                double[] b = v(Math.sin(t) * 8.6, -3.6, -Math.cos(t) * 8.6 + 0.5);
                fill(C(b, add(b, v(Math.sin(t) * 1.4, -2.6, -Math.cos(t) * 1.4)), 1.2, 0.62), skin);
            }
            eyes(v(2.8, 3.6, -6.2), 1.8, v(0.4, 0.1, -1));
            line(v(-1.2, 0.6, -6.6), v(1.2, 0.6, -6.6), v(0, 0, -1), 0x8E4A2A, 0.5);
            return v(0, 10.5, 0.5);
        });
        d("trench_leviathan", "swim", SIDE, () -> {
            int skin = 0x1C2830, belly = 0x2E4250, glowC = 0x4DFFDF;
            double[][] p = {v(0, 2, -12), v(0, 0, -6), v(1.5, -1, 0), v(-1.5, 0, 6), v(1, 1.5, 12), v(0, 0, 18), v(0, -1.5, 24)};
            serpent(p, 4.6, 1.0, pathCs(p, skin, belly));
            ridge(p, 0.1, 1.0, 2.2, 4.6, 1.0, c(0x26343E));
            fill(E(0, 2.5, -15, 5.2, 4.6, 5.4), cs(skin, belly, 1));
            fill(E(0, -1, -15.5, 4.8, 2.4, 5.4), belly);
            for (double x = -3.6; x <= 3.7; x += 1.2) mark(v(x, 0.6, -20.4), v(0, 0, -1), 0.5, 0xF0F0E0);
            fill(tube(new double[][]{v(0, 7, -15), v(0, 11, -17), v(0, 11.5, -21), v(0, 9.5, -23)}, 0.8, 0.65), skin);
            glow = true;
            fill(ball(v(0, 8.4, -23.6), 1.7), glowC);
            for (double t = 0.12; t < 0.9; t += 0.08) {
                double[] q = along(p, t);
                double r = 4.6 - 3.6 * t;
                mark(add(q, v(r, -0.4, 0)), v(1, 0, 0), 0.6, glowC);
                mark(add(q, v(-r, -0.4, 0)), v(-1, 0, 0), 0.6, glowC);
            }
            eyes(v(4.2, 4.2, -17), 1.3, v(1, 0.3, -0.6), glowC, WHITE);
            glow = false;
            return v(0, 7.4, -13.5);
        });
    }

    // ================================================================ 14 Bioluminescent Bay
    static void biolum() {
        d("glow_plankton", "hover", FRONT, () -> {
            glow = true;
            fill(ball(v(0, 0, 0), 6.8), gy(0x00BFA5, 0x64FFDA, -6, 6));
            int[] cols = {0x18FFFF, 0x76FF03, 0x40C4FF, 0xEEFF41};
            int n = 9;
            for (int i = 0; i < n; i++) {
                double yy = 1 - 2 * (i + 0.5) / n, rr = Math.sqrt(1 - yy * yy), ph = i * 2.399963;
                double[] dir = v(Math.cos(ph) * rr, yy, Math.sin(ph) * rr);
                if (dir[2] < -0.5) continue;
                fill(ball(mul(dir, 9.4), 1.2 + hash(i, 0, 0, 5) * 0.8), cols[i % 4]);
            }
            glow = false;
            eyes(v(2.6, 1.2, -6.2), 1.7, v(0.2, 0.1, -1));
            line(v(-1.2, -1.8, -6.6), v(1.2, -1.8, -6.6), v(0, 0, -1), 0x00594C, 0.5);
            return v(0, 6.8, 0);
        });
        d("lantern_fish", "swim", SIDE, () -> {
            double[] t = fish(30, 13, 8, 0x1E2A44, 0x7080A0, 0x2C3A58, 0, true);
            mark(v(2.6, 1.3, -10.8), v(1, 0.15, -0.3), 2.0, EYE);
            mark(v(-2.6, 1.3, -10.8), v(-1, 0.15, -0.3), 2.0, EYE);
            mark(v(2.4, 2.1, -11.4), v(1, 0.15, -0.3), 0.5, WHITE);
            mark(v(-2.4, 2.1, -11.4), v(-1, 0.15, -0.3), 0.5, WHITE);
            glow = true;
            for (double z = -9; z <= 7; z += 2.2) {
                for (double y : new double[]{-3.2, -1.2}) {
                    mark(v(4, y, z), v(1, -0.3, 0), 0.5, 0x7CF5FF);
                    mark(v(-4, y, z), v(-1, -0.3, 0), 0.5, 0x7CF5FF);
                }
            }
            glow = false;
            return t;
        });
        d("comb_jelly", "hover", FRONT, () -> {
            fill(E(0, 0, 0, 6.6, 9.4, 6.6), gy(0xA7DDF0, 0xE0F6FF, -9, 9));
            glow = true;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + Math.PI / 8;
                int col = java.awt.Color.HSBtoRGB(i / 8f, 0.7f, 1f) & 0xFFFFFF;
                for (double t = -0.8; t <= 0.8; t += 0.1) {
                    double y = t * 9.4, rr = 6.6 * Math.sqrt(1 - t * t);
                    mark(v(Math.cos(a) * rr, y, Math.sin(a) * rr), v(Math.cos(a), 0, Math.sin(a)), 0.55, col);
                }
            }
            glow = false;
            fill(M(tube(new double[][]{v(1.5, -9, 0), v(2.5, -13, -0.5), v(1.5, -16, 0.5), v(2.5, -18, 0)}, 0.7, 0.62)), 0xC8EEF8);
            eyes(v(2.2, 2, -6.4), 1.4, v(0.3, 0.1, -1));
            line(v(-1, -0.6, -6.5), v(1, -0.6, -6.5), v(0, 0, -1), 0x3A7A90, 0.5);
            return v(0, 9.4, 0);
        });
        d("firefly_squid", "swim", FRONT, () -> {
            double[] t = squid(0.9, 0x283593, 0x3949AB, 0x1A237E);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), 0x40C4FF, 0.07, 9));
            paint(below(-10), c(0x82B1FF));
            glow = false;
            return t;
        });
        d("glow_shark", "swim", SIDE, () -> {
            double[] t = shark(42, 12, 10, 0x15222E, 0x2A3E52, 0x101A24);
            glow = true;
            line2(v(5, 0.8, -15), v(2.5, 0.8, 12), 0x4DFFF3);
            paint(B(-30, -30, -30, 30, 30, 30), over(speck(c(0), 0x4DFFF3, 0.04, 7), 1.5));
            glow = false;
            return t;
        });
        d("star_whale", "swim", SIDE, () -> {
            double[] t = whale(48, 15, 14, 0x1A2352, 0x2E3C78, -3, true, 2);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), 0xFFF59D, 0.025, 11));
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), WHITE, 0.01, 12));
            for (double x = -3; x <= 3; x += 1.5) line(v(x, -7, -21), v(x, -7.4, -10), v(0, -1, 0), 0x80D8FF, 0.5);
            mark(v(5.6, -0.3, -16.8), v(1, 0, -0.25), 1.3, 0x80D8FF);
            mark(v(-5.6, -0.3, -16.8), v(-1, 0, -0.25), 1.3, 0x80D8FF);
            glow = false;
            return t;
        });
    }

    // ================================================================ 15 Volcanic Vent
    static void volcanic() {
        d("magma_crab", "walk", SIDE, () -> {
            double[] t = crab(22, 0x2B2420, 0x3C322B, 0x2E2622, 0);
            glow = true;
            paint(above(4), veins(0xFF6D00, 3.4, 0.035, 5));
            glow = false;
            return t;
        });
        d("vent_worm", "hover", FRONT, () -> {
            int tube = 0xE8E0D4, ring = 0xBFB4A4, plume = 0xE53935;
            double[][] worms = {{0, -12, 0, 3.6, 17}, {-6, -12, 2.5, 2.3, 12}, {5.8, -12, 2, 2.3, 10}};
            for (double[] w : worms) {
                double x = w[0], y = w[1], z = w[2], r = w[3], h = w[4];
                fill(L(1, y, y + h, k(r), k(r), k(x), k(z)), bands(c(tube), ring, 1, y, 2.6, 0.7));
                fill(E(x, y + h + 2, z, r * 1.4, 2.8, r * 1.4), (px, py, pz) -> ((Math.atan2(pz - z, px - x) * 4 / Math.PI) % 1 + 1) % 1 < 0.25 ? sh(plume, 0.7) : plume);
            }
            fill(E(0, -12.5, 1, 10, 2, 7), cells(c(0x3A3230), 0x2A2220, 2.4, 0.5, 4, 0.2));
            glow = true;
            paint(E(0, -12.5, 1, 10.2, 2.2, 7.2), veins(0xFF6D00, 2.6, 0.05, 4));
            glow = false;
            eyes(v(1.7, 0, -3.2), 1.1, v(0.3, 0, -1));
            line(v(-0.8, -2.2, -3.6), v(0.8, -2.2, -3.6), v(0, 0, -1), 0x5A5048, 0.5);
            return v(0, 10, 0);
        });
        d("ember_fish", "swim", SIDE, () -> {
            double[] t = fish(32, 14, 9, 0x7A1A0A, 0xFF8A3D, 0xFF5A1F, 0, true);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), over(speck(c(0), 0xFFD54F, 0.07, 5), -3));
            paint(behind(13), c(0xFF8A3D));
            glow = false;
            return t;
        });
        d("lava_eel", "swim", SIDE, () -> {
            double[][] p = {v(0, 2, -14), v(1.5, 0.5, -8), v(-2, -0.5, -1), v(2, 0.5, 6), v(-1.5, 0, 13), v(0, 1, 20)};
            serpent(p, 3.6, 1.0, pathCs(p, 0x2A2220, 0x3A2E2A));
            eelHead(v(0, 2.4, -16.5), 1.1, 0x2A2220, 0x3A2E2A, 0xFFD54F, true);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), veins(0xFF7A1A, 3.0, 0.04, 9));
            glow = false;
            return v(0, 5.8, -16.5);
        });
        d("fire_shrimp", "swim", SIDE, () -> {
            double[] t = shrimp(1.0, 0xD32F2F, 0xB71C1C, 0xF4F4F4);
            paint(B(-30, -30, -30, 30, 30, 30), speck(c(0), WHITE, 0.05, 5));
            return t;
        });
        d("inferno_kraken", "hover", FRONT, () -> {
            double R = 9.5;
            double[] t = octo(R, 0x5A1410, 0x2E0A08, 0xFF8A3D, 1.15, true);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), (x, y, z) -> {
                double h = Math.hypot(x, z);
                return h > R * 1.3 && y < 0 ? mix(0xFF6D00, 0xFFEB3B, clamp((h - R * 1.3) / (R * 0.5), 0, 1)) : 0;
            });
            mark(v(R * 0.42, R * 0.32, -R * 0.68), v(0.5, 0.1, -1), 1.0, 0xFF9100);
            mark(v(-R * 0.42, R * 0.32, -R * 0.68), v(-0.5, 0.1, -1), 1.0, 0xFF9100);
            glow = false;
            return t;
        });
    }

    // ================================================================ 16 Atlantis
    static void atlantis() {
        d("atlantean_guard", "walk", FRONT, () -> {
            int armor = 0x26A69A;
            chibi(0xC68E62, armor, 0x00695C, 0x5D4037, 0x3E2723, true);
            paint(and(E(0, 16.6, 0, 6.1, 5.7, 5.5), above(18.4)), armor);
            paint(and(E(0, 16.6, 0, 6.1, 5.7, 5.5), B(-10, 17.8, -10, 10, 18.6, 10)), GOLD);
            fill(fan(1.4, v(0, 21.6, -2), v(0, 25, 0.5), v(0, 24.4, 4), v(0, 20.5, 4.6)), gy(GOLD_D, GOLD, 20, 25));
            mark(v(0, 9, -3.2), v(0, 0, -1), 1.3, GOLD);
            paint(B(-6, 4.6, -6, 6, 5.4, 6), GOLD);
            fill(M(E(4.4, 11.6, 0, 2.2, 1.4, 2.6)), GOLD);
            fill(C(v(6, 1, -2), v(6.4, 18, -2.6), 0.7), GOLD);
            fill(C(v(4.6, 18.2, -2.6), v(8.2, 18.2, -2.6), 0.7), GOLD);
            for (double x : new double[]{4.6, 6.4, 8.2}) fill(C(v(x, 18.2, -2.6), v(x, x == 6.4 ? 22 : 20.8, -2.7), 0.7, 0.4), GOLD);
            return v(0, 25, 0);
        });
        d("merfolk_scout", "swim", FRONT, () -> {
            int hair = 0x26A69A;
            chibi(0xE8B48A, 0x00897B, 0, 0, hair, false);
            merTail(cells(gy(0x2E7D32, 0x66BB6A, -5, 5), 0x1B5E20, 1.4, 0.4, 3, 0.15), 0x80CBC4);
            fill(tube(new double[][]{v(0, 15, 4), v(0, 10, 5.4), v(0, 6, 5)}, 3.6, 2.0, 1.3, 1), hair);
            fill(C(v(5.6, -2, -1.2), v(6.2, 16, -2.8), 0.7), 0x8D6E63);
            fill(C(v(6.2, 16, -2.8), v(6.3, 18.8, -3), 1.0, 0.4), 0xCFD8DC);
            return v(0, 22, 0);
        });
        d("orichalcum_crab", "walk", SIDE, () -> {
            double[] t = crab(22, 0xE6A23C, 0xF8D890, 0xD48A28, 0);
            paint(B(-30, -30, -30, 30, 30, 30), cracks(0xB87A1E, 3.2, 0.35, 12));
            glow = true;
            fill(ball(v(0, t[1] - 0.3, -1), 1.7), 0x1DE9B6);
            glow = false;
            return t;
        });
        d("hippocampus", "swim", SIDE, () -> hippo(0x26A69A, 0xB2DFDB, 0x00796B, 0x80CBC4, 0x00695C));
        d("atlantean_sage", "hover", FRONT, () -> {
            int robe = 0xE0F2F1, beard = 0xF5F5F5;
            chibi(0xD9A57A, robe, robe, 0, beard, false);
            fill(Ly(0.4, 6, sp(5.4, 4.6, 4.0), sp(4.2, 3.6, 3.2), k(0)), (x, y, z) -> y < 1.8 ? 0x26A69A : robe);
            paint(Ly(4.5, 12.2, k(4.6), k(3.4), k(0)), (x, y, z) -> Math.abs(x) < 1 && z < 0 ? 0x26A69A : 0);
            fill(and(E(0, 12.4, -2.8, 3.8, 4.6, 2.6), below(14.6)), beard);
            paint(and(E(0, 16.6, 0, 5.9, 5.5, 5.3), B(-10, 18.6, -10, 10, 19.4, 10)), GOLD);
            glow = true;
            mark(v(0, 19, -5.2), v(0, 0, -1), 0.8, 0x64FFDA);
            fill(ball(v(-6.4, 23, -2.4), 2.0), 0x64FFDA);
            glow = false;
            fill(C(v(-6, 0.5, -1.5), v(-6.4, 21, -2.4), 0.75), 0x8D6E63);
            for (int i = 0; i < 3; i++) {
                double a = Math.toRadians(i * 120);
                fill(C(v(-6.4, 20.6, -2.4), v(-6.4 + Math.cos(a) * 2.2, 23.6, -2.4 + Math.sin(a) * 2.2), 0.65), GOLD);
            }
            return v(0, 22, 0);
        });
        d("sea_king", "hover", FRONT, () -> {
            int skin = 0xD9A57A;
            chibi(skin, skin, 0, 0, 0xECEFF1, false);
            merTail(cells(gy(0x1565C0, 0x42A5F5, -5, 5), GOLD, 1.5, 0.35, 8, 0.12), 0xFFD54F);
            paint(and(Ly(4.5, 12.2, k(4.6), k(3.4), k(0)), above(9.6)), GOLD);
            fill(M(E(4.3, 11.6, 0, 2.3, 1.5, 2.7)), GOLD);
            fill(and(E(0, 12.0, -2.8, 4.4, 5.4, 2.8), below(14.6)), 0xECEFF1);
            paint(and(E(0, 16.6, 0, 5.9, 5.5, 5.3), B(-10, 18.6, -10, 10, 19.6, 10)), GOLD);
            glow = true;
            mark(v(0, 19.1, -5.2), v(0, 0, -1), 0.9, 0x40C4FF);
            glow = false;
            fill(C(v(6, -3, -2), v(6.4, 18, -2.6), 0.75), GOLD);
            fill(C(v(4.4, 18.2, -2.6), v(8.4, 18.2, -2.6), 0.75), GOLD);
            for (double x : new double[]{4.4, 6.4, 8.4}) fill(C(v(x, 18.2, -2.6), v(x, x == 6.4 ? 22.6 : 21, -2.7), 0.75, 0.4), GOLD);
            return v(0, 21.4, 0);
        });
    }

    // ================================================================ 17 The Abyss
    static void abyss() {
        d("abyss_leech", "swim", SIDE, () -> {
            int skin = 0x2A1A3A, belly = 0x3E2A52;
            double[][] p = {v(0, 1, -14), v(0, 2.5, -7), v(1.5, 1, 0), v(-1.5, -0.5, 7), v(0, 0.5, 14)};
            serpent(p, 4.2, 3.0, pathBands(p, pathCs(p, skin, belly), sh(skin, 0.7), 9, 0.12));
            glow = true;
            paint(tube(p, 4.6, 3.4), pathBands(p, c(0), 0xB388FF, 9, 0.05));
            glow = false;
            fill(E(0, 1, -18, 3.8, 3.8, 1.2), 0x4A2A5A);
            mark(v(0, 1, -19.5), v(0, 0, -1), 1.6, 0x0A0510);
            for (int i = 0; i < 9; i++) {
                double a = i * 2 * Math.PI / 9;
                mark(v(Math.cos(a) * 2.5, 1 + Math.sin(a) * 2.5, -19.5), v(0, 0, -1), 0.5, WHITE);
            }
            glow = true;
            eyes(v(2, 4.4, -14.5), 1.3, v(0.4, 1, -0.4), 0xEA80FC, WHITE);
            glow = false;
            fill(E(0, 0.5, 16.5, 3.4, 3.4, 1.5), sh(skin, 0.8));
            return v(0, 5.2, -12);
        });
        d("void_ray", "swim", HIGH, () -> {
            double[] t = ray(48, 30, 0x0E0818, 0x1E1030, true);
            glow = true;
            paint(B(-30, -30, -30, 30, 30, 30), (x, y, z) -> Math.abs(x) > 18 || (Math.abs(x) > 6 && z > 9) ? 0xAA00FF : 0);
            paint(above(0.6), speck(c(0), 0xE1BEE7, 0.04, 9));
            glow = false;
            return t;
        });
        d("deep_one", "walk", FRONT, () -> {
            int scale = 0x2E7D6A, belly = 0x8FBFA8, fin = 0x4DB6AC;
            chibi(scale, 0x1B4F44, scale, sh(scale, 0.8), 0, true);
            paint(and(frontOf(-1.5), B(-10, 4, -10, 10, 12, 10)), belly);
            paint(E(0, 16.6, 0, 5.8, 5.4, 5.2), cells(c(scale), sh(scale, 0.75), 1.3, 0.3, 4, 0.15));
            for (int s = -1; s <= 1; s += 2) {
                mark(v(s * 3.6, 17, -3.8), v(0.7 * s, 0.1, -0.7), 1.9, 0xFFEB3B);
                mark(v(s * 3.8, 17, -4.0), v(0.7 * s, 0.1, -0.7), 0.9, EYE);
                fill(fan(1.4, v(s * 5.2, 17.5, 0), v(s * 8.5, 20.5, 1.5), v(s * 8.8, 16, 2.5), v(s * 5.4, 15, 1.4)), fin);
            }
            line(v(-3, 13.6, -4.6), v(3, 13.6, -4.6), v(0, 0, -1), 0x0E2A24, 0.5);
            fill(fan(1.4, v(0, 21.6, -2), v(0, 24.6, 1), v(0, 22, 4.5), v(0, 19.6, 4.4)), fin);
            return v(0, 24, 0);
        });
        d("kraken", "hover", FRONT, () -> {
            double R = 10;
            double[] t = octo(R, 0x6A1B2E, 0x3E0E1C, 0xF0B0C0, 1.3, false);
            for (int s = -1; s <= 1; s += 2) {
                mark(v(s * R * 0.42, R * 0.32, -R * 0.68), v(0.5 * s, 0.1, -1), 1.8, 0xFFD54F);
                line(v(s * R * 0.43, R * 0.32 + 1.2, -R * 0.7), v(s * R * 0.43, R * 0.32 - 1.2, -R * 0.7), v(0.5 * s, 0.1, -1), EYE, 0.5);
            }
            return t;
        });
        d("leviathan", "swim", SIDE, () -> {
            int skin = 0x2A1640, belly = 0x5E3A8C, spine = 0xD500F9, horn = 0xE1BEE7;
            double[][] p = {v(0, 2, -12), v(0, 0.5, -5), v(0, -0.5, 2), v(1.5, 1, 9), v(-1, 0, 15), v(0, -2, 21), v(0, -1, 26)};
            serpent(p, 4.4, 0.9, cells(pathCs(p, skin, belly), sh(skin, 0.7), 1.8, 0.4, 13, 0.1));
            double[][] neck = {v(0, 2, -12), v(0, 5, -15), v(0, 7, -17)};
            fill(tube(neck, 3.6, 3.2), pathCs(neck, skin, belly));
            dragonHead(v(0, 7.6, -19), 1.0, skin, belly, horn, spine, true, true);
            glow = true;
            spikes(p, 0.05, 0.92, 10, 2.6, 4.4, 0.9, spine);
            glow = false;
            fill(M(fan(1.4, v(3.6, -1, -8), v(9, -3.5, -5), v(8, -2.6, -2), v(3.6, -1.4, -4))), belly);
            fill(fan(1.4, v(0, -1, 25.5), v(0, 3.5, 27.4), v(0, -5.5, 27.4)), belly);
            return v(0, 12.2, -18.5);
        });
        d("poseidons_steed", "swim", SIDE, () -> {
            double[] t = hippo(0xF5F0E6, 0xFFFFFF, 0x4DD0E1, 0x4DD0E1, GOLD);
            paint(R(E(0, 11.8, -12, 3.0, 3.2, 4.8), v(0, 11.8, -12), 0, 28, 0), (x, y, z) -> Math.abs(z + 12.6) < 0.7 ? GOLD : 0);
            paint(E(0, 2, -4, 4.8, 5.2, 5.8), (x, y, z) -> z < -7.5 && y > 1 ? GOLD : 0);
            glow = true;
            paint(fan(1.6, v(0, 14.4, -10.6), v(0, 11, -5.4), v(0, 7, -2.8), v(0, 6, 0.5), v(0, 10.5, -4.2), v(0, 15.6, -8.8)), speck(c(0), 0xE0FFFF, 0.15, 3));
            glow = false;
            return t;
        });
    }

    // ================================================================ 18 Leviathan's Throne
    static void throne() {
        d("throne_wyrm", "swim", SIDE, () -> {
            int skin = 0x4A148C, belly = GOLD;
            double[][] p = {v(0, 2, -13), v(1.5, 0.5, -7), v(-2, -0.5, 0), v(2, 0.5, 7), v(-1.5, 0, 14), v(0, 1, 21)};
            serpent(p, 3.8, 1.0, pathBands(p, pathCs(p, skin, belly), sh(skin, 0.7), 12, 0.1));
            dragonHead(v(0, 3.2, -16), 1.05, skin, belly, GOLD, 0xFFD54F, false, true);
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(-60 + i * 30);
                double[] b = v(Math.sin(a) * 2.6, 5.8, -15.4 + Math.cos(a) * 1.2);
                fill(C(b, add(b, v(Math.sin(a) * 1.2, 3.4 - Math.abs(i - 2) * 0.6, 1.2)), 0.9, 0.35), GOLD);
            }
            spikes(p, 0.1, 0.9, 8, 1.8, 3.8, 1.0, GOLD);
            return v(0, 9.6, -15.4);
        });
        d("abyss_herald", "hover", FRONT, () -> {
            int robe = 0x1A1026, inner = 0x05030A, eyeC = 0xE040FB, shard = 0xD500F9;
            fill(Ly(-8, 10, sp(6.6, 5.8, 5.0, 4.4, 4.2), sp(5.4, 4.8, 4.3, 3.8, 3.6), k(0.5)), robe);
            for (int i = 0; i < 10; i++) {
                double a = i * 2 * Math.PI / 10 + 0.2, cx = Math.cos(a), cz = Math.sin(a);
                fill(C(v(cx * 5.8, -7.4, cz * 4.8 + 0.5), v(cx * 6.2, -10.2 - (i % 2) * 1.6, cz * 5.1 + 0.5), 1.7, 0.62), robe);
            }
            paint(B(-10, -8.2, -10, 10, -7.0, 10), GOLD);
            paint(and(Ly(-8, 10, k(1.4), k(10), k(0)), frontOf(-2)), (x, y, z) -> y > -7 ? GOLD : 0);
            fill(M(C(v(4.2, 8, 0.4), v(6.2, 3.2, -2.4), 1.8, 2.3)), robe);
            paint(M(E(6.2, 3.2, -2.4, 2.6, 1.2, 2.6)), GOLD);
            fill(E(0, 14, 0.5, 5.6, 5.4, 5.4), robe);
            fill(C(v(0, 17.6, 2.4), v(0, 21.4, 5.2), 2.6, 0.62), robe);
            cut(E(0, 13.5, -3.5, 3.8, 4.0, 3.4));
            paint(E(0, 13.5, -3.5, 4.3, 4.5, 3.9), inner);
            paint(minus(E(0, 13.5, -3.5, 5.0, 5.2, 4.6), E(0, 13.5, -3.5, 4.3, 4.5, 3.9)), GOLD);
            glow = true;
            mark(v(1.6, 13.8, -2), v(0, 0, -1), 0.9, eyeC);
            mark(v(-1.6, 13.8, -2), v(0, 0, -1), 0.9, eyeC);
            glow = false;
            fill(C(v(6.0, 3.6, -3.6), v(9.4, 6.6, -7.6), 0.75, 2.1), (x, y, z) -> (((x + y - z) * 0.9) % 2 + 2) % 2 < 0.55 ? GOLD_D : GOLD);
            cut(ball(v(9.9, 7.0, -8.2), 1.4));
            glow = true;
            for (double[] q : new double[][]{{-8.6, 13, -1}, {-9.4, 2.5, 1.5}, {9.2, 15, 1.5}}) {
                double[] c = v(q[0], q[1], q[2]);
                fill(U(C(add(c, v(0, 2.0, 0)), c, 0.62, 1.2), C(c, add(c, v(0, -2.0, 0)), 1.2, 0.62)), shard);
            }
            glow = false;
            return v(0, 21, 3);
        });
        d("void_kraken", "hover", FRONT, () -> {
            double R = 10;
            double[] t = octo(R, 0x140C20, 0x2A1446, 0x7C4DFF, 1.3, true);
            glow = true;
            mark(v(R * 0.42, R * 0.32, -R * 0.68), v(0.5, 0.1, -1), 1.9, 0xE040FB);
            mark(v(-R * 0.42, R * 0.32, -R * 0.68), v(-0.5, 0.1, -1), 1.9, 0xE040FB);
            glow = false;
            mark(v(R * 0.42, R * 0.32, -R * 0.68), v(0.5, 0.1, -1), 0.7, WHITE);
            mark(v(-R * 0.42, R * 0.32, -R * 0.68), v(-0.5, 0.1, -1), 0.7, WHITE);
            return t;
        });
        d("primordial_whale", "swim", SIDE, () -> {
            double[] t = whale(48, 16, 15, 0x5E6B5E, 0x9EA89A, -2.5, true, 2);
            paint(B(-30, -30, -30, 30, 30, 30), veins(0x3E4A3E, 3.2, 0.04, 21));
            for (double[] q : new double[][]{{2, 7.4, -14}, {-3, 7.2, -11}, {1, 8, -4}, {-2.5, 7.6, 2}, {3.4, 6.4, 6}, {5.6, 3.6, -15}}) {
                fill(ball(v(q[0], q[1], q[2]), 1.4), 0xD8D4C8);
                mark(v(q[0], q[1] + 1, q[2]), v(0, 1, 0), 0.5, 0x4A443A);
            }
            glow = true;
            mark(v(6.0, -0.3, -16.8), v(1, 0, -0.25), 1.0, 0xFFB300);
            mark(v(-6.0, -0.3, -16.8), v(-1, 0, -0.25), 1.0, 0xFFB300);
            glow = false;
            return t;
        });
        d("leviathan_spawn", "swim", SIDE, () -> {
            int skin = 0x00838F, belly = 0xB2EBF2;
            double[][] p = {v(0, 1, -6), v(0, 0, 0), v(1.5, -0.5, 6), v(-1, 0, 11), v(0, 1, 15)};
            serpent(p, 4.6, 1.0, pathCs(p, skin, belly));
            dragonHead(v(0, 3.6, -10), 1.15, skin, belly, 0xE0F7FA, 0x18FFFF, true, false);
            eyes(add(v(0, 3.6, -10), v(2.9, 1.3, -2.2)), 1.8, v(1, 0.45, -0.5));
            fill(M(fan(1.4, v(4, -1, -2), v(8, -3, 0), v(7, -1.5, 2.5), v(4, -1, 1))), belly);
            ridge(p, 0.2, 1.0, 1.4, 4.6, 1.0, c(0x4DD0E1));
            fill(fan(1.4, v(0, 1, 15), v(0, 4.5, 18.5), v(0, -2.5, 18.5)), 0x4DD0E1);
            return v(0, 8.6, -10);
        });
        d("leviathans_throne_leviathan", "swim", SIDE, () -> {
            int skin = 0x004D40, belly = 0xA7FFEB, glowC = 0x64FFDA;
            double[][] p = {v(0, 3, -10), v(0, 1, -4), v(0, 0, 2), v(1.5, 1.5, 8), v(-1.5, 0, 14), v(0, -2, 20), v(0, -1, 26)};
            serpent(p, 4.8, 1.0, cells(pathCs(p, skin, belly), sh(skin, 0.7), 1.8, 0.4, 31, 0.12));
            double[][] neck = {v(0, 3, -10), v(0, 6, -14), v(0, 7.6, -16.5)};
            fill(tube(neck, 3.8, 3.3), pathCs(neck, skin, belly));
            dragonHead(v(0, 8, -18.5), 1.1, skin, belly, GOLD, glowC, true, true);
            fill(M(tube(new double[][]{v(2.2, 7, -24), v(4.6, 5.4, -23), v(6.6, 3, -20), v(7.2, 0.6, -16.5)}, 0.75, 0.62)), GOLD);
            glow = true;
            spikes(p, 0.04, 0.92, 11, 2.8, 4.8, 1.0, glowC);
            fill(M(fan(1.4, v(4, -1.5, -6), v(10.5, -4, -3), v(9.5, -2.6, 1), v(4, -1.6, -2))), glowC);
            fill(fan(1.4, v(0, -1, 25.5), v(0, 4, 27.4), v(0, -6, 27.4)), glowC);
            glow = false;
            return v(0, 13, -17.5);
        });
    }

    // ================================================================ eggs
    /** pattern: waves spots stripes zigzag bands planks swirl cracks scales stars. glow: the pattern colours glow. */
    record EggLook(int base, int a, int b, String pattern, boolean glow) {}
    static final Map<String, EggLook> EGGS = new HashMap<>();
    static {
        EGGS.put("shallows", new EggLook(0xF3E2B3, 0x4FC3F7, 0xFFFFFF, "waves", false));
        EGGS.put("tide_pool", new EggLook(0x80DEEA, 0xFF8A65, 0x7E57C2, "spots", false));
        EGGS.put("kelp_forest", new EggLook(0x7CB342, 0x33691E, 0xC5E1A5, "stripes", false));
        EGGS.put("seagrass_meadow", new EggLook(0xDCEDC8, 0x8BC34A, 0x558B2F, "zigzag", false));
        EGGS.put("coral_reef", new EggLook(0xFF8AC0, 0xFF7043, 0xFFEB3B, "spots", false));
        EGGS.put("pearl_bed", new EggLook(0xFCE4EC, 0xE1BEE7, 0xFFFFFF, "bands", false));
        EGGS.put("lagoon", new EggLook(0xC8E6C9, 0x66BB6A, 0xF48FB1, "spots", false));
        EGGS.put("mangrove_swamp", new EggLook(0x8D6E63, 0x5D4037, 0x7CB342, "spots", false));
        EGGS.put("shipwreck", new EggLook(0xA1887F, GOLD, 0x5D4037, "planks", false));
        EGGS.put("open_ocean", new EggLook(0x1E63E9, 0xFFFFFF, 0x90CAF9, "waves", false));
        EGGS.put("hurricane_seas", new EggLook(0x78909C, 0xECEFF1, 0xFFEB3B, "swirl", false));
        EGGS.put("glacier_bay", new EggLook(0xE1F5FE, 0x81D4FA, 0xFFFFFF, "cracks", false));
        EGGS.put("hadal_trench", new EggLook(0x263238, 0x4DD0E1, 0x80CBC4, "stars", true));
        EGGS.put("bioluminescent_bay", new EggLook(0x0D1B3E, 0x18FFFF, 0x76FF03, "spots", true));
        EGGS.put("volcanic_vent", new EggLook(0x212121, 0xFF6D00, 0xFFD54F, "veins", true));
        EGGS.put("atlantis", new EggLook(0x4DD0E1, GOLD, 0x00838F, "bands", false));
        EGGS.put("the_abyss", new EggLook(0x1A0A2A, 0xD500F9, 0x7C4DFF, "swirl", true));
        EGGS.put("leviathans_throne", new EggLook(0x4A148C, GOLD, 0xE040FB, "scales", true));
    }

    static Sh eggSolid() {
        DoubleUnaryOperator r = sc(sp(0.35, 0.78, 0.95, 1.0, 0.97, 0.88, 0.72, 0.48, 0.12), 14.5);
        return Ly(-20, 21, r, r, k(0));
    }

    static void eggShape(EggLook e, int seed) {
        Sh egg = eggSolid();
        Pt p = eggPaint(e, seed);
        fill(egg, p);
        if (e.glow()) {
            glow = true;
            paint(egg, (x, y, z) -> {
                int col = p.at(x, y, z);
                return col == e.a() || col == e.b() ? col : 0;
            });
            glow = false;
        }
    }

    static Pt eggPaint(EggLook e, int seed) {
        int base = e.base(), a = e.a(), b = e.b();
        return switch (e.pattern()) {
            case "waves" -> (x, y, z) -> {
                double w = y + 2.2 * Math.sin(Math.atan2(z, x) * 4);
                if (w < -8) return a;
                if (w < -6) return b;
                if (Math.abs(w - 4) < 1.2) return a;
                if (Math.abs(w - 12) < 0.8) return b;
                return base;
            };
            case "stripes" -> (x, y, z) -> {
                double s = Math.atan2(z, x) * 6 / Math.PI + Math.sin(y * 0.35) * 0.6;
                double m = ((s % 2) + 2) % 2;
                return m < 0.7 ? a : m < 0.9 ? b : base;
            };
            case "zigzag" -> (x, y, z) -> {
                double ang = Math.atan2(z, x);
                double zz = y - 3 * Math.abs(((ang * 8 / Math.PI) % 2 + 2) % 2 - 1);
                double m = ((zz % 9) + 9) % 9;
                return m < 2.2 ? a : m < 3.2 ? b : base;
            };
            case "bands" -> (x, y, z) -> {
                double m = ((y + 21) % 8 + 8) % 8;
                return m < 1.8 ? a : m < 2.6 ? b : base;
            };
            case "planks" -> (x, y, z) -> {
                if (Math.abs(y - 5) < 1.3 || Math.abs(y + 9) < 1.3) return a;
                double ang = Math.atan2(z, x);
                return ((ang * 7 / Math.PI) % 1 + 1) % 1 < 0.1 ? b : base;
            };
            case "swirl" -> (x, y, z) -> {
                double s = Math.atan2(z, x) / (2 * Math.PI) + y / 14.0;
                s -= Math.floor(s);
                return s < 0.2 ? a : s < 0.28 ? b : base;
            };
            case "cracks" -> {
                Pt cr = cracks(a, 5.2, 0.5, seed);
                Pt spk = speck(c(base), b, 0.03, seed + 1);
                yield (x, y, z) -> { int c0 = cr.at(x, y, z); return c0 != 0 ? c0 : spk.at(x, y, z); };
            }
            case "veins" -> {
                Pt vn = veins(a, 3.6, 0.04, seed);
                Pt spk = speck(c(base), b, 0.02, seed + 1);
                yield (x, y, z) -> { int c0 = vn.at(x, y, z); return c0 != 0 ? c0 : spk.at(x, y, z); };
            }
            case "scales" -> (x, y, z) -> {
                double ry = (y + 30) / 4.6;
                int row = (int) Math.floor(ry);
                double cu = Math.atan2(z, x) * 9 / (2 * Math.PI) + (row % 2) * 0.5;
                double lu = cu - Math.floor(cu) - 0.5, lv = 1 - (ry - row);
                double d = Math.sqrt(lu * lu * 4 + lv * lv);
                if (Math.abs(d - 0.92) < 0.075) return a;
                if (d < 0.35 && hash((int) Math.floor(cu), row, 0, seed) < 0.18) return b;
                return sh(base, 1.12 - d * 0.25);
            };
            case "stars" -> speck(speck(c(base), a, 0.05, seed), b, 0.03, seed + 1);
            default -> spots(speck(c(base), b, 0.05, seed + 1), a, 3.4, 0.64, seed);
        };
    }

    /** The Dragon Egg on the podium at the lake (abyssal:dragon_egg). Sits on y = -16 (the bottom of the block space). */
    static void dragonEgg() {
        DoubleUnaryOperator r = sc(sp(0.45, 0.82, 0.97, 1.0, 0.96, 0.86, 0.7, 0.46, 0.12), 11.2);
        Sh egg = Ly(-15, 15.5, r, r, k(0));
        fill(egg, cells(gy(0x1A0B2E, 0x3E1C64, -15, 15), 0x0A0414, 2.2, 0.5, 77, 0.3));
        glow = true;
        paint(egg, speck(c(0), 0xE040FB, 0.03, 78));
        Pt veins = cracks(0xD500F9, 4.6, 0.4, 79);
        paint(egg, (x, y, z) -> noise(x / 4, y / 4, z / 4, 80) > 0.56 ? veins.at(x, y, z) : 0);
        glow = false;
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(45 + i * 90), cx = Math.cos(a), cz = Math.sin(a);
            fill(tube(new double[][]{v(cx * 6, -15.5, cz * 6), v(cx * 11.2, -12, cz * 11.2), v(cx * 12.2, -6.5, cz * 12.2), v(cx * 10.8, -2, cz * 10.8)}, 1.7, 0.65),
                    gy(GOLD_D, GOLD, -16, -2));
        }
        fill(L(1, -16, -14.6, k(7.8), k(7.8), k(0), k(0)), GOLD_D);
    }
}
