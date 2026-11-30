package dev.threesixty;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ThreeSixtyConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("threesixty.json");

	public static final float MIN_SPEED = 0.5f;
	public static final float MAX_SPEED = 5.0f;

	/** Включена ли функция. */
	public boolean enabled = false;
	/** Скорость: оборотов в секунду (0.5 .. 5). */
	public float speed = 2.0f;
	/** Плавность: 0 = равномерно, 1 = максимально плавно (разгон/торможение). */
	public float smoothness = 0.5f;

	private static ThreeSixtyConfig instance = new ThreeSixtyConfig();

	public static ThreeSixtyConfig get() {
		return instance;
	}

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				ThreeSixtyConfig loaded = GSON.fromJson(Files.readString(FILE), ThreeSixtyConfig.class);
				if (loaded != null) {
					instance = loaded;
					instance.speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, instance.speed));
					instance.smoothness = Math.max(0f, Math.min(1f, instance.smoothness));
				}
			}
		} catch (Exception e) {
			ThreeSixtyMod.LOGGER.warn("Не удалось прочитать конфиг, используются значения по умолчанию", e);
		}
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (IOException e) {
			ThreeSixtyMod.LOGGER.warn("Не удалось сохранить конфиг", e);
		}
	}
}
