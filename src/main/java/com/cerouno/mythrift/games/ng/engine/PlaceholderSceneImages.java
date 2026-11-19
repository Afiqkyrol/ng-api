package com.cerouno.mythrift.games.ng.engine;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * A free test card instead of a real picture: the prompt the image model would get, drawn as text. It lets the whole flow
 * (the button, the prompt writer, the characters' looks, storage) be tried before paying for an image model.
 */
@Component
@ConditionalOnProperty(name = "app.story.images.provider", havingValue = "placeholder", matchIfMissing = true)
public class PlaceholderSceneImages implements SceneImages {

    private static final int SIZE = 1024;
    private static final int LINE_CHARS = 58;

    @Override
    public Picture draw(String positive, String negative, boolean mature) {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"" + SIZE + "\" height=\"" + SIZE + "\" viewBox=\"0 0 " + SIZE
                + " " + SIZE + "\">");
        svg.append("<defs><linearGradient id=\"g\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">"
                + "<stop offset=\"0\" stop-color=\"#1d2433\"/><stop offset=\"1\" stop-color=\"#0d1017\"/></linearGradient></defs>");
        svg.append("<rect width=\"100%\" height=\"100%\" fill=\"url(#g)\"/>");
        svg.append("<rect x=\"24\" y=\"24\" width=\"" + (SIZE - 48) + "\" height=\"" + (SIZE - 48)
                + "\" rx=\"20\" fill=\"none\" stroke=\"#3b4760\" stroke-width=\"2\" stroke-dasharray=\"10 8\"/>");
        svg.append("<text x=\"64\" y=\"104\" font-family=\"sans-serif\" font-size=\"40\" font-weight=\"700\" fill=\"#e6e9f0\">"
                + "Scene preview</text>");
        svg.append("<text x=\"64\" y=\"150\" font-family=\"sans-serif\" font-size=\"24\" fill=\"#8a94a8\">"
                + "Test image. The real picture will be drawn from these tags.</text>");
        int y = 220;
        for (String line : wrap(positive, LINE_CHARS)) {
            if (y > SIZE - 80) break;
            svg.append("<text x=\"64\" y=\"" + y + "\" font-family=\"monospace\" font-size=\"26\" fill=\"#c9d3e6\">")
                    .append(escape(line)).append("</text>");
            y += 38;
        }
        svg.append("</svg>");
        return new Picture("image/svg+xml", svg.toString().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String name() {
        return "placeholder";
    }

    /** The text in lines of at most width characters, broken between words. */
    static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : (text == null ? "" : text.trim()).split("\\s+")) {
            if (word.isEmpty()) continue;
            if (!line.isEmpty() && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(" ");
            line.append(word);
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
