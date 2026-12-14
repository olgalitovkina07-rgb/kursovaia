package rocket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rocket.data.TrendCollector;
import rocket.data.TrendFile;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrendFileTest {

    @Test
    void saveAndLoadRoundTrip(@TempDir Path tempDir) throws Exception {
        TrendCollector source = new TrendCollector();
        source.addSample(0, 0, 0, 1000);
        source.addSample(1, 5, 10, 900);
        source.addSample(2, 25, 20, 800);

        Path file = tempDir.resolve("trends.bin");
        TrendFile.save(file, source);
        TrendCollector loaded = TrendFile.load(file);

        assertEquals(source.getAltitude().size(), loaded.getAltitude().size());
        assertEquals(source.getVelocity().size(), loaded.getVelocity().size());
        assertEquals(source.getMass().size(), loaded.getMass().size());
        for (int i = 0; i < source.getAltitude().size(); i++) {
            assertEquals(source.getAltitude().get(i).t(), loaded.getAltitude().get(i).t(), 1e-9);
            assertEquals(source.getAltitude().get(i).value(), loaded.getAltitude().get(i).value(), 1e-9);
            assertEquals(source.getVelocity().get(i).value(), loaded.getVelocity().get(i).value(), 1e-9);
            assertEquals(source.getMass().get(i).value(), loaded.getMass().get(i).value(), 1e-9);
        }
    }
}
