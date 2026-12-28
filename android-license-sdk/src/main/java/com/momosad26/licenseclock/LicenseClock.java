package com.momosad26.licenseclock;

import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;

import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Offline license time, shared by all import paths and licenses of this installation. API 24+. */
public final class LicenseClock {
    private LicenseClock() {}
    private static final String ALIAS = "lmanager.clock.v1";
    private static final String TRANSFORM = "AES/GCM/NoPadding";
    private static final long DAY = 86_400_000L;
    private static final String MANUAL = "Activa «Fecha y hora automáticas» en los ajustes del dispositivo.";
    private static final String DRIFT = "Activa «Fecha y hora automáticas» y espera a que el teléfono corrija la fecha y la hora.";
    private static final String ERROR = "No se pudo verificar el registro de hora. Vuelve a intentarlo. Si continúa, contacta con soporte sin borrar los datos.";

    public static final class Reading {
        public final long seconds;
        public final String error;
        private Reading(long millis, String error) {
            this.error = error;
            this.seconds = error == null ? millis / 1000L : -1L;
        }
        public boolean allowed() { return error == null; }
    }

    // One writer even when called concurrently by the WebView bridge and Activity.
    public static synchronized Reading check(Context context) {
        try {
            int boot = Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT);
            boolean auto = Settings.Global.getInt(context.getContentResolver(), Settings.Global.AUTO_TIME) == 1;
            AtomicFile file = new AtomicFile(new File(context.getNoBackupFilesDir(), ALIAS));
            KeyStore keys = KeyStore.getInstance("AndroidKeyStore");
            keys.load(null);
            SecretKey key = (SecretKey) keys.getKey(ALIAS, null);
            boolean existing = file.getBaseFile().exists() || new File(file.getBaseFile() + ".bak").exists();
            if (existing != (key != null)) return new Reading(0, ERROR);
            JSONObject state = existing ? read(file, key, context) : new JSONObject();
            long elapsed = SystemClock.elapsedRealtime();
            long wall = System.currentTimeMillis();
            if (!existing && !auto) return new Reading(0, MANUAL);

            long expected = wall;
            long floor = 0;
            long suspect = 0;
            boolean newBoot = false;
            if (existing) {
                int previousBoot = state.getInt("boot");
                long previousElapsed = state.getLong("elapsed");
                floor = state.getLong("effective");
                suspect = state.getLong("suspect");
                newBoot = boot != previousBoot;
                if (boot < previousBoot || (!newBoot && elapsed < previousElapsed))
                    return new Reading(0, ERROR);
                if (newBoot) {
                    // Uptime is a lower bound. Android cannot measure the powered-off interval.
                    expected = floor + elapsed;
                    if (suspect != 0) suspect += elapsed;
                } else {
                    long delta = elapsed - previousElapsed;
                    expected = state.getLong("expected") + delta;
                    if (suspect != 0) suspect += delta;
                }
            }

            // Keep the projected time, never re-anchor to small wall-clock adjustments.
            // Preserve evidence of a known forward jump across a restart.
            boolean pendingBoot = newBoot || state.optBoolean("pendingBoot", false);
            boolean stillAhead = pendingBoot && suspect != 0
                    && wall - expected >= DAY - 500 && Math.abs(wall - suspect) < DAY;
            if (pendingBoot && auto && !stillAhead && wall > expected) expected = wall;
            long offset = wall - expected;
            // Round to the nearest second to absorb sampling jitter at exactly +/-24h.
            boolean drift = Math.round(Math.abs(offset) / 1000.0) >= DAY / 1000;
            boolean blocked = !auto || drift;
            if (drift && offset > 0 && !pendingBoot) suspect = wall;
            if (!blocked) suspect = 0;
            long effective = Math.max(floor, expected);
            if (!blocked) effective = Math.max(effective, wall);

            // Coalesce duplicate UI/bridge reads. Security transitions are always committed.
            if (existing && !pendingBoot && state.getBoolean("blocked") == blocked
                    && state.getLong("suspect") == suspect && elapsed - state.getLong("elapsed") < 1000
                    && state.getLong("effective") / 1000 == effective / 1000)
                return new Reading(effective, drift ? DRIFT : auto ? null : MANUAL);
            JSONObject next = new JSONObject()
                    .put("boot", boot).put("elapsed", elapsed).put("expected", expected)
                    .put("effective", effective).put("blocked", blocked)
                    .put("suspect", suspect).put("pendingBoot", pendingBoot && blocked);
            if (key == null) key = generate();
            write(file, key, context, next);
            return new Reading(effective, drift ? DRIFT : auto ? null : MANUAL);
        } catch (Exception unavailable) {
            return new Reading(0, ERROR);
        }
    }

    private static SecretKey generate() throws Exception {
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return generator.generateKey();
    }

    private static JSONObject read(AtomicFile file, SecretKey key, Context context) throws Exception {
        byte[] bytes = file.readFully();
        if (bytes.length < 28) throw new IllegalStateException();
        Cipher cipher = Cipher.getInstance(TRANSFORM);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, bytes, 0, 12));
        cipher.updateAAD(context.getPackageName().getBytes(StandardCharsets.UTF_8));
        return new JSONObject(new String(cipher.doFinal(bytes, 12, bytes.length - 12), StandardCharsets.UTF_8));
    }

    private static void write(AtomicFile file, SecretKey key, Context context, JSONObject state) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORM);
        cipher.init(Cipher.ENCRYPT_MODE, key);
        cipher.updateAAD(context.getPackageName().getBytes(StandardCharsets.UTF_8));
        byte[] encrypted = cipher.doFinal(state.toString().getBytes(StandardCharsets.UTF_8));
        FileOutputStream output = file.startWrite();
        try {
            output.write(cipher.getIV());
            output.write(encrypted);
            file.finishWrite(output);
        } catch (Exception failure) {
            file.failWrite(output);
            throw failure;
        }
    }
}
