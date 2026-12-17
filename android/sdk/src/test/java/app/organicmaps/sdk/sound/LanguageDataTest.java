package app.organicmaps.sdk.sound;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.speech.tts.TextToSpeech;
import java.util.List;
import java.util.Locale;
import org.junit.Test;

public class LanguageDataTest
{
  private static final Locale MALAY = new Locale("ms");
  private static final Locale ENGLISH_MALAYSIA = new Locale("en", "MY");

  private static LanguageData language(String code, boolean downloaded) throws LanguageData.NotAvailableException
  {
    final TextToSpeech tts = mock(TextToSpeech.class);
    when(tts.isLanguageAvailable(any()))
        .thenReturn(downloaded ? TextToSpeech.LANG_AVAILABLE : TextToSpeech.LANG_MISSING_DATA);
    return new LanguageData(code, code, tts);
  }

  private static String choose(String pickedCode, Locale appLocale, LanguageData... langs)
  {
    final LanguageData res = LanguageData.choose(pickedCode, appLocale, List.of(langs));
    return res == null ? null : res.internalCode;
  }

  @Test
  public void followsAppLanguageUntilUserPicks() throws LanguageData.NotAvailableException
  {
    final LanguageData en = language("en", true);
    final LanguageData ms = language("ms", true);
    assertEquals("en", choose("", ENGLISH_MALAYSIA, en, ms));
    assertEquals("ms", choose("", MALAY, en, ms));
    assertEquals("en", choose("en", MALAY, en, ms));
    assertEquals("ms", choose("ms", ENGLISH_MALAYSIA, en, ms));
  }

  @Test
  public void fallsBackWhenVoiceIsNotDownloaded() throws LanguageData.NotAvailableException
  {
    final LanguageData en = language("en", true);
    final LanguageData ms = language("ms", false);
    assertEquals("en", choose("", MALAY, en, ms));
    assertEquals("en", choose("ms", MALAY, en, ms));
    assertNull(choose("ms", MALAY, language("en", false), ms));
  }
}
