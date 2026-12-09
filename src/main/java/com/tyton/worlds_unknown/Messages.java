package com.tyton.worlds_unknown;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.text.Text;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;


public final class Messages {
  private static final Map<String, String> ENGLISH = loadEnglish();

  private Messages() {
  }

  public static Text get(String key, Object... args) {
    return Text.translatableWithFallback(key, ENGLISH.getOrDefault(key, key), args);
  }

  private static Map<String, String> loadEnglish() {
    try (InputStream in = Messages.class.getResourceAsStream("/assets/worlds_unknown/lang/en_us.json")) {
      if (in == null) {
        throw new IllegalStateException("en_us.json is missing from the mod jar");
      }
      return new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
          new TypeToken<Map<String, String>>() {
          }.getType());
    } catch (Exception e) {
      WorldsUnknown.LOGGER.error("Could not load English messages", e);
      return Map.of();
    }
  }
}
