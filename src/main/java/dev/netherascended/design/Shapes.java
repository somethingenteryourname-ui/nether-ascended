package dev.netherascended.design;

/** Solid shapes drawn into a Store. */
public final class Shapes {
    private Shapes() {}

    public interface Mat {
        B at(int x, int y, int z);
    }

    static double[] norm(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z) + 1e-9;
        return new double[]{x / l, y / l, z / l};
    }

    static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    /** Tapered round limb from a to b. */
    static void limb(Store s, double ax, double ay, double az, double ra, double bx, double by, double bz, double rb, Mat m) {
        double rm = Math.max(ra, rb);
        int x0 = (int) Math.floor(Math.min(ax, bx) - rm), x1 = (int) Math.ceil(Math.max(ax, bx) + rm);
        int y0 = (int) Math.floor(Math.min(ay, by) - rm), y1 = (int) Math.ceil(Math.max(ay, by) + rm);
        int z0 = (int) Math.floor(Math.min(az, bz) - rm), z1 = (int) Math.ceil(Math.max(az, bz) + rm);
        double vx = bx - ax, vy = by - ay, vz = bz - az, l2 = vx * vx + vy * vy + vz * vz + 1e-9;
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    double t = ((x - ax) * vx + (y - ay) * vy + (z - az) * vz) / l2;
                    t = Math.max(0, Math.min(1, t));
                    double dx = x - ax - t * vx, dy = y - ay - t * vy, dz = z - az - t * vz;
                    double r = ra + (rb - ra) * t;
                    if (dx * dx + dy * dy + dz * dz <= r * r) {
                        B b = m.at(x, y, z);
                        if (b != null) s.set(x, y, z, b);
                    }
                }
            }
        }
    }

    static void ellipsoid(Store s, double cx, double cy, double cz, double rx, double ry, double rz, Mat m) {
        for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++) {
            for (int z = (int) Math.floor(cz - rz); z <= cz + rz; z++) {
                for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) {
                    double a = (x - cx) / rx, b = (y - cy) / ry, c = (z - cz) / rz;
                    if (a * a + b * b + c * c <= 1) {
                        B q = m.at(x, y, z);
                        if (q != null) s.set(x, y, z, q);
                    }
                }
            }
        }
    }

    static void box(Store s, int x0, int y0, int z0, int x1, int y1, int z1, Mat m) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
                    B b = m.at(x, y, z);
                    if (b != null) s.set(x, y, z, b);
                }
            }
        }
    }

    static void box(Store s, int x0, int y0, int z0, int x1, int y1, int z1, B b) {
        box(s, x0, y0, z0, x1, y1, z1, (x, y, z) -> b);
    }

    interface Arc {
        boolean has(double angle);
    }

    /** Thin round ring with the given axis. */
    static void ring(Store s, double cx, double cy, double cz, double radius, double thick, double[] axis, Mat m, Arc arc) {
        double[] n = norm(axis[0], axis[1], axis[2]);
        double[] u = Math.abs(n[1]) > 0.9 ? cross(n, new double[]{1, 0, 0}) : cross(n, new double[]{0, 1, 0});
        u = norm(u[0], u[1], u[2]);
        double[] v = cross(n, u);
        int steps = (int) (radius * 2 * Math.PI * 2);
        for (int i = 0; i < steps; i++) {
            double a = i * 2 * Math.PI / steps;
            if (arc != null && !arc.has(a)) continue;
            double c = Math.cos(a) * radius, d = Math.sin(a) * radius;
            double x = cx + u[0] * c + v[0] * d, y = cy + u[1] * c + v[1] * d, z = cz + u[2] * c + v[2] * d;
            int q = (int) Math.ceil(thick);
            int ix = (int) Math.round(x), iy = (int) Math.round(y), iz = (int) Math.round(z);
            for (int dx = -q; dx <= q; dx++) for (int dy = -q; dy <= q; dy++) for (int dz = -q; dz <= q; dz++) {
                double ex = ix + dx - x, ey = iy + dy - y, ez = iz + dz - z;
                if (ex * ex + ey * ey + ez * ez <= thick * thick) s.set(ix + dx, iy + dy, iz + dz, m.at(ix + dx, iy + dy, iz + dz));
            }
        }
    }

    /** Flat triangle, one or more blocks thick. */
    static void triangle(Store s, double[] a, double[] b, double[] c, double thick, Mat m) {
        double e1 = Math.sqrt(sq(b[0] - a[0]) + sq(b[1] - a[1]) + sq(b[2] - a[2]));
        double e2 = Math.sqrt(sq(c[0] - a[0]) + sq(c[1] - a[1]) + sq(c[2] - a[2]));
        double[] n = norm3(cross(sub(b, a), sub(c, a)));
        int n1 = (int) Math.ceil(e1 * 2) + 1, n2 = (int) Math.ceil(e2 * 2) + 1;
        int layers = (int) Math.ceil(thick * 2);
        for (int i = 0; i <= n1; i++) {
            double u = i / (double) n1;
            for (int j = 0; j <= n2; j++) {
                double v = j / (double) n2;
                if (u + v > 1.0001) break;
                for (int k = 0; k <= layers; k++) {
                    double o = layers == 0 ? 0 : (k / (double) layers - 0.5) * thick;
                    int x = (int) Math.round(a[0] + (b[0] - a[0]) * u + (c[0] - a[0]) * v + n[0] * o);
                    int y = (int) Math.round(a[1] + (b[1] - a[1]) * u + (c[1] - a[1]) * v + n[1] * o);
                    int z = (int) Math.round(a[2] + (b[2] - a[2]) * u + (c[2] - a[2]) * v + n[2] * o);
                    B q = m.at(x, y, z);
                    if (q != null) s.set(x, y, z, q);
                }
            }
        }
    }

    static double sq(double v) {
        return v * v;
    }

    static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    static double[] norm3(double[] a) {
        return norm(a[0], a[1], a[2]);
    }

    /** Smooth curve through points {x,y,z,r}; returns samples about half a block apart. */
    static java.util.List<double[]> curve(double[][] p) {
        java.util.List<double[]> out = new java.util.ArrayList<>();
        for (int i = 0; i < p.length - 1; i++) {
            double[] a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(p.length - 1, i + 2)];
            double len = Math.sqrt(sq(c[0] - b[0]) + sq(c[1] - b[1]) + sq(c[2] - b[2]));
            int n = Math.max(2, (int) (len * 1.2));
            for (int k = 0; k < n; k++) {
                double t = k / (double) n, t2 = t * t, t3 = t2 * t;
                double[] q = new double[4];
                for (int j = 0; j < 4; j++) {
                    q[j] = 0.5 * (2 * b[j] + (c[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * t2 + (-a[j] + 3 * b[j] - 3 * c[j] + d[j]) * t3);
                }
                q[3] = Math.max(0.4, q[3]);
                out.add(q);
            }
        }
        out.add(p[p.length - 1].clone());
        return out;
    }

    static void tube(Store s, java.util.List<double[]> c, Mat m) {
        for (int i = 0; i + 1 < c.size(); i++) {
            double[] a = c.get(i), b = c.get(i + 1);
            limb(s, a[0], a[1], a[2], a[3], b[0], b[1], b[2], b[3], m);
        }
    }
}
