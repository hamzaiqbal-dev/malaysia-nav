package app.organicmaps.sdk.sound;

import android.speech.tts.TextToSpeech;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * {@code LanguageData} describes single voice language managed by {@link TtsPlayer}.
 * Supported languages are listed in {@code libs/platform/languages.hpp}, for details see comments there.
 */
public class LanguageData
{
  static class NotAvailableException extends Exception
  {
    NotAvailableException(Locale locale)
    {
      super("Locale \"" + locale + "\" is not supported by current TTS engine");
    }
  }

  public final Locale locale;
  public final String name;
  public final String internalCode;
  public final boolean downloaded;

  LanguageData(String line, String name, ToIntFunction<Locale> availability)
      throws NotAvailableException, IllegalArgumentException
  {
    this.name = name;

    String[] parts = line.split(":");
    String code = (parts.length > 1 ? parts[1] : null);

    parts = parts[0].split("-");
    String language = parts[0];
    internalCode = (code == null ? language : code);

    String country = (parts.length > 1 ? parts[1] : "");
    locale = new Locale(language, country);

    // TextToSpeech.isLanguageAvailable() may throw IllegalArgumentException if the TTS is corrupted internally.
    int status = availability.applyAsInt(locale);
    if (status < TextToSpeech.LANG_MISSING_DATA)
      throw new NotAvailableException(locale);

    downloaded = (status >= TextToSpeech.LANG_AVAILABLE);
  }

  /** The user's pick if its voice is downloaded, then the app language, then English. */
  @Nullable
  static LanguageData choose(@NonNull String pickedCode, @NonNull Locale appLocale, @NonNull List<LanguageData> langs)
  {
    LanguageData res = findDownloaded(langs, lang -> lang.matchesInternalCode(pickedCode));
    if (res == null)
      res = findDownloaded(langs, lang -> lang.matchesLocale(appLocale));
    if (res == null)
      res = findDownloaded(langs, lang -> lang.matchesLocale(Locale.US));
    return res;
  }

  @Nullable
  private static LanguageData findDownloaded(@NonNull List<LanguageData> langs,
                                             @NonNull Predicate<LanguageData> matcher)
  {
    for (LanguageData lang : langs)
      if (lang.downloaded && matcher.test(lang))
        return lang;
    return null;
  }

  boolean matchesLocale(Locale locale)
  {
    String lang = locale.getLanguage();
    if (!lang.equals(this.locale.getLanguage()))
      return false;

    if ("zh".equals(lang))
    {
      // Auto-pick one Chinese variant per region: Cantonese for HK/MO,
      // Traditional script for TW, Simplified script everywhere else.
      // Generic "yue" is intentionally never auto-selected (user picks it manually).
      String expectedCode = switch (locale.getCountry())
      {
        case "HK" -> "yue-HK";
        case "MO" -> "yue-MO";
        case "TW" -> "zh-Hant";
        default -> "zh-Hans";
      };
      return expectedCode.equals(internalCode);
    }

    return true;
  }

  boolean matchesInternalCode(String internalCode)
  {
    return this.internalCode.equals(internalCode);
  }

  @Override
  public String toString()
  {
    return name + ": " + locale + ", internal: " + internalCode + (downloaded ? " - " : " - NOT ") + "downloaded";
  }
}
