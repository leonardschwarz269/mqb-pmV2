package com.mqbcoding.stats;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * Package visibility на Android 11+: CarStatsClient ищет провайдера через
 * queryIntentServices(CAR_STATS_PROVIDER). aauto-vex-vag v2.4 имеет app id
 * de.vw.exlap.android, а java-пакет сервиса — com.github.martoreto.aauto.vex.vag.
 */
public class AndroidManifestQueriesTest {

    @Test
    public void queriesMatchAautoVexVagV24AppId() throws IOException {
        String manifest = readManifest();

        assertTrue("<queries> must declare the real aauto-vex-vag v2.4 app id",
                manifest.contains("<package android:name=\"de.vw.exlap.android\""));
        assertTrue("CAR_STATS_PROVIDER action must be queryable on Android 11+",
                manifest.contains("<action android:name=\"com.github.martoreto.aauto.vex.CAR_STATS_PROVIDER\""));
        assertTrue("Torque provider must stay visible",
                manifest.contains("<package android:name=\"org.prowl.torque\""));
        assertFalse("The java service package is not the application id",
                manifest.contains("<package android:name=\"com.github.martoreto.aauto.vex.vag\""));
    }

    private static String readManifest() throws IOException {
        for (String candidate : new String[]{"src/main/AndroidManifest.xml", "app/src/main/AndroidManifest.xml"}) {
            Path path = Paths.get(candidate);
            if (Files.exists(path)) {
                return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            }
        }
        throw new IOException("AndroidManifest.xml not found relative to the test working directory");
    }
}
