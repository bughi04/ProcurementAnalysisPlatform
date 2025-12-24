package org.example.util;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

public class SoundManager {
    private static final Map<String, Clip> soundCache = new HashMap<>();

    public static final String SOUND_STARTUP = "startup";
    public static final String SOUND_BUTTON_CLICK = "button";
    public static final String SOUND_ALERT = "alert";
    public static final String SOUND_SUCCESS = "success";
    public static final String SOUND_ERROR = "error";
    public static final String SOUND_THEME_CHANGE = "theme_change";

    private static float volume = 0.7f;
    private static boolean soundEnabled = true;

    public static void initialize() {
        System.out.println("Java classpath: " + System.getProperty("java.class.path"));

        try {
            System.out.println("Initializing sound system...");

            Map<String, String[]> soundFilesToTry = new HashMap<>();
            soundFilesToTry.put(SOUND_STARTUP, new String[]{"startup.wav", "sounds/startup.wav", "/sounds/startup.wav"});
            soundFilesToTry.put(SOUND_BUTTON_CLICK, new String[]{"button_click.wav", "sounds/button_click.wav", "/sounds/button_click.wav"});
            soundFilesToTry.put(SOUND_ALERT, new String[]{"alert.wav", "sounds/alert.wav", "/sounds/alert.wav"});
            soundFilesToTry.put(SOUND_ERROR, new String[]{"error.wav", "sounds/error.wav", "/sounds/error.wav"});
            soundFilesToTry.put(SOUND_SUCCESS, new String[]{"success.wav", "sounds/success.wav", "/sounds/success.wav"});
            soundFilesToTry.put(SOUND_THEME_CHANGE, new String[]{"theme_change.wav", "sounds/theme_change.wav", "/sounds/theme_change.wav"});

            for (Map.Entry<String, String[]> entry : soundFilesToTry.entrySet()) {
                String soundName = entry.getKey();
                String[] paths = entry.getValue();

                boolean loaded = false;
                for (String path : paths) {
                    if (loadSoundFile(soundName, path)) {
                        loaded = true;
                        break;
                    }
                }

                if (!loaded) {
                    File soundsDir = new File("src/resources/sounds");
                    if (soundsDir.exists() && soundsDir.isDirectory()) {
                        for (File file : soundsDir.listFiles()) {
                            if (file.getName().equals(soundName + ".wav")) {
                                if (loadSoundFromFile(soundName, file)) {
                                    loaded = true;
                                    break;
                                }
                            }
                        }
                    }

                    soundsDir = new File("resources/sounds");
                    if (!loaded && soundsDir.exists() && soundsDir.isDirectory()) {
                        for (File file : soundsDir.listFiles()) {
                            if (file.getName().equals(soundName + ".wav")) {
                                if (loadSoundFromFile(soundName, file)) {
                                    loaded = true;
                                    break;
                                }
                            }
                        }
                    }
                }

                if (!loaded) {
                    System.out.println("Creating fallback sound for: " + soundName);
                    createFallbackSound(soundName);
                }
            }

            System.out.println("Sound system initialization complete. Loaded " + soundCache.size() + " sounds.");
        } catch (Exception e) {
            System.err.println("Error initializing sound system: " + e.getMessage());
            e.printStackTrace();
            soundEnabled = false;
        }
    }

    private static boolean loadSoundFile(String soundName, String path) {
        try {
            System.out.println("Trying to load sound '" + soundName + "' from path: " + path);

            InputStream inputStream = null;

            if (inputStream == null) {
                inputStream = SoundManager.class.getResourceAsStream(path);
                if (inputStream != null) {
                    System.out.println("Method 1 worked for: " + path);
                }
            }

            if (inputStream == null) {
                inputStream = SoundManager.class.getClassLoader().getResourceAsStream(path);
                if (inputStream != null) {
                    System.out.println("Method 2 worked for: " + path);
                }
            }

            if (inputStream == null) {
                inputStream = ClassLoader.getSystemResourceAsStream(path);
                if (inputStream != null) {
                    System.out.println("Method 3 worked for: " + path);
                }
            }

            if (inputStream == null) {
                URL url = SoundManager.class.getResource(path);
                if (url != null) {
                    inputStream = url.openStream();
                    if (inputStream != null) {
                        System.out.println("Method 4 worked for: " + path);
                    }
                }
            }

            if (inputStream != null) {
                AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(inputStream);
                Clip clip = AudioSystem.getClip();
                clip.open(audioInputStream);

                soundCache.put(soundName, clip);
                System.out.println("Successfully loaded sound: " + path);
                return true;
            } else {
                System.out.println("Could not find sound resource: " + path);
                return false;
            }
        } catch (Exception e) {
            System.out.println("Error loading sound " + path + ": " + e.getMessage());
            return false;
        }
    }

    private static boolean loadSoundFromFile(String soundName, File file) {
        try {
            System.out.println("Trying to load sound from file: " + file.getAbsolutePath());

            AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(file);
            Clip clip = AudioSystem.getClip();
            clip.open(audioInputStream);

            soundCache.put(soundName, clip);
            System.out.println("Successfully loaded sound from file: " + file.getAbsolutePath());
            return true;
        } catch (Exception e) {
            System.out.println("Error loading sound from file " + file.getAbsolutePath() + ": " + e.getMessage());
            return false;
        }
    }

    private static boolean createFallbackSound(String soundName) {
        try {
            Clip clip = AudioSystem.getClip();

            AudioFormat format = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    44100,
                    16,
                    1,
                    2,
                    44100,
                    false);

            byte[] data;
            int lengthInFrames;

            switch (soundName) {
                case SOUND_BUTTON_CLICK:
                case SOUND_THEME_CHANGE:
                    lengthInFrames = 4000;
                    data = new byte[lengthInFrames * 2];
                    for (int i = 0; i < lengthInFrames; i++) {
                        short amplitude = (short)(i < 1000 ? 32767 * Math.sin((i * 2 * Math.PI * 880) / 44100) :
                                32767 * Math.sin((i * 2 * Math.PI * 880) / 44100) * Math.exp(-i/500.0));
                        data[i*2] = (byte) amplitude;
                        data[i*2+1] = (byte)(amplitude >> 8);
                    }
                    break;

                case SOUND_ALERT:
                case SOUND_ERROR:
                    lengthInFrames = 11025;
                    data = new byte[lengthInFrames * 2];
                    for (int i = 0; i < lengthInFrames; i++) {
                        double t = i / 44100.0;
                        short amplitude;
                        if (i < 5000) {
                            amplitude = (short)(32767 * Math.sin(2 * Math.PI * 880 * t));
                        } else {
                            amplitude = (short)(32767 * Math.sin(2 * Math.PI * 660 * t));
                        }
                        data[i*2] = (byte) amplitude;
                        data[i*2+1] = (byte)(amplitude >> 8);
                    }
                    break;

                case SOUND_SUCCESS:
                case SOUND_STARTUP:
                    lengthInFrames = 22050;
                    data = new byte[lengthInFrames * 2];
                    double[] frequencies = {523.25, 659.25, 783.99, 1046.50};
                    int framesPer = lengthInFrames / 4;

                    for (int j = 0; j < 4; j++) {
                        for (int i = 0; i < framesPer; i++) {
                            double t = i / 44100.0;
                            int idx = j * framesPer + i;
                            short amplitude = (short)(32767 * Math.sin(2 * Math.PI * frequencies[j] * t)
                                    * Math.exp(-i/(framesPer * 0.7)));
                            data[idx*2] = (byte) amplitude;
                            data[idx*2+1] = (byte)(amplitude >> 8);
                        }
                    }
                    break;

                default:
                    lengthInFrames = 8000;
                    data = new byte[lengthInFrames * 2];
                    for (int i = 0; i < lengthInFrames; i++) {
                        double t = i / 44100.0;
                        short amplitude = (short)(32767 * Math.sin(2 * Math.PI * 440 * t) * (1 - i/(double)lengthInFrames));
                        data[i*2] = (byte) amplitude;
                        data[i*2+1] = (byte)(amplitude >> 8);
                    }
                    break;
            }

            AudioInputStream ais = new AudioInputStream(
                    new java.io.ByteArrayInputStream(data),
                    format,
                    data.length / format.getFrameSize());

            clip.open(ais);
            soundCache.put(soundName, clip);

            System.out.println("Created synthetic fallback sound for: " + soundName);
            return true;

        } catch (LineUnavailableException | IOException e) {
            System.err.println("Error creating fallback sound: " + e.getMessage());
            return false;
        }
    }

    public static void playSound(String soundName) {
        if (!soundEnabled) {
            System.out.println("Sound is disabled - not playing: " + soundName);
            return;
        }

        Clip clip = soundCache.get(soundName);
        if (clip == null) {
            System.err.println("Sound not loaded: " + soundName);
            return;
        }

        try {
            clip.stop();
            clip.setFramePosition(0);

            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float range = gainControl.getMaximum() - gainControl.getMinimum();
                float gain = (range * volume) + gainControl.getMinimum();
                gainControl.setValue(gain);
            }

            clip.start();
            System.out.println("Playing sound: " + soundName);
        } catch (Exception e) {
            System.err.println("Error playing sound " + soundName + ": " + e.getMessage());
        }
    }

    public static void setVolume(float volume) {
        SoundManager.volume = Math.max(0.0f, Math.min(1.0f, volume));
    }

    public static void toggleSound() {
        soundEnabled = !soundEnabled;
        System.out.println("Sound " + (soundEnabled ? "enabled" : "disabled"));
    }

    public static boolean isSoundEnabled() {
        return soundEnabled;
    }

    public static void cleanup() {
        for (Clip clip : soundCache.values()) {
            clip.close();
        }
        soundCache.clear();
        System.out.println("Sound resources cleaned up");
    }
}