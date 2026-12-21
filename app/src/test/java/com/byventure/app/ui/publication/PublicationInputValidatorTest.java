package com.byventure.app.ui.publication;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.byventure.app.data.remote.dto.request.CreatePublicationRequest;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

public class PublicationInputValidatorTest {

    @Test
    public void acceptsRussianTitleAndCaptionWithPunctuationAndNewlines() {
        String caption = "Незабываемые выходные в Бресте!\n"
                + "Посетили крепость, прогулялись по историческому центру — и попробовали местную кухню.";

        assertNull(PublicationInputValidator.validateTitle("Исторический Брест"));
        assertNull(PublicationInputValidator.validateCaption(caption));
        assertEquals(caption, PublicationInputValidator.normalizeDescription(caption));
        assertEquals("Исторический Брест",
                PublicationInputValidator.normalizeTitle("  Исторический Брест  "));
    }

    @Test
    public void rejectsEmptyTitleAndOverlongFields() {
        assertEquals(PublicationInputValidator.Error.TITLE_REQUIRED,
                PublicationInputValidator.validateTitle("   "));
        assertEquals(PublicationInputValidator.Error.CAPTION_TOO_LONG,
                PublicationInputValidator.validateCaption(repeat("я", 256)));
        assertNull(PublicationInputValidator.normalizeDescription("   \n  "));
    }

    @Test
    public void requestJsonKeepsUtf8CyrillicAndLineBreaks() {
        String caption = "Первая строка.\nВторая строка — с тире и запятыми!";
        CreatePublicationRequest request = new CreatePublicationRequest(
                42L, "Исторический Брест", caption, null, null);

        String json = new Gson().toJson(request);
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();

        assertEquals(42L, object.get("travelId").getAsLong());
        assertEquals("Исторический Брест", object.get("title").getAsString());
        assertEquals(caption, object.get("description").getAsString());
    }

    private String repeat(String value, int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            builder.append(value);
        }
        return builder.toString();
    }
}
