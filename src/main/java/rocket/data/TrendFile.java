package rocket.data;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class TrendFile {
    private static final int MAGIC = 0x52545245;
    private static final int VERSION = 1;
    private static final int MAX_POINTS = 10_000_000;

    private TrendFile() {
    }

    public static void save(Path path, TrendCollector collector) throws IOException {
        List<TrendCollector.Point> altitude = collector.getAltitude();
        List<TrendCollector.Point> velocity = collector.getVelocity();
        List<TrendCollector.Point> mass = collector.getMass();
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(path)))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            writeSeries(out, altitude);
            writeSeries(out, velocity);
            writeSeries(out, mass);
        }
    }

    public static TrendCollector load(Path path) throws IOException {
        TrendCollector collector = new TrendCollector();
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(path)))) {
            int magic = in.readInt();
            int version = in.readInt();
            if (magic != MAGIC) {
                throw new IOException("Файл трендов имеет неверный формат");
            }
            if (version != VERSION) {
                throw new IOException("Неподдерживаемая версия файла трендов: " + version);
            }
            List<TrendCollector.Point> altitude = readSeries(in);
            List<TrendCollector.Point> velocity = readSeries(in);
            List<TrendCollector.Point> mass = readSeries(in);
            int count = Math.min(altitude.size(), Math.min(velocity.size(), mass.size()));
            for (int i = 0; i < count; i++) {
                collector.addSample(
                        altitude.get(i).t(),
                        altitude.get(i).value(),
                        velocity.get(i).value(),
                        mass.get(i).value());
            }
        }
        return collector;
    }

    private static void writeSeries(DataOutputStream out, List<TrendCollector.Point> points) throws IOException {
        out.writeInt(points.size());
        for (TrendCollector.Point point : points) {
            out.writeDouble(point.t());
            out.writeDouble(point.value());
        }
    }

    private static List<TrendCollector.Point> readSeries(DataInputStream in) throws IOException {
        int size = in.readInt();
        if (size < 0 || size > MAX_POINTS) {
            throw new IOException("Некорректное количество точек в файле трендов: " + size);
        }
        java.util.ArrayList<TrendCollector.Point> points = new java.util.ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            double t = in.readDouble();
            double value = in.readDouble();
            points.add(new TrendCollector.Point(t, value));
        }
        return points;
    }
}
