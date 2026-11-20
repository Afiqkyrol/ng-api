package com.cerouno.mythrift.games.ng.engine;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * A free stand-in for real clips: the scene picture slowly zooming for five seconds, with the motion prompt over it, as
 * an animated SVG. Used until app.story.videos.provider is set to civitai.
 */
@Component
@ConditionalOnProperty(name = "app.story.videos.provider", havingValue = "placeholder", matchIfMissing = true)
public class PlaceholderSceneVideos implements SceneVideos {

    @Override
    public String name() {
        return "placeholder";
    }

    @Override
    public Clip animate(Still still, String prompt, String negative, boolean mature, int seconds, Act act) {
        String picture = "data:" + still.contentType() + ";base64," + Base64.getEncoder().encodeToString(still.data());
        StringBuilder svg = new StringBuilder("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">
                <rect width="1024" height="1024" fill="#14121d"/>
                <g><image href="%s" width="1024" height="1024" preserveAspectRatio="xMidYMid slice"/>
                <animateTransform attributeName="transform" type="scale" values="1;1.12" dur="5s" repeatCount="indefinite"
                  additive="sum"/>
                <animateTransform attributeName="transform" type="translate" values="0 0;-61 -61" dur="5s" repeatCount="indefinite"
                  additive="sum"/></g>
                <rect y="884" width="1024" height="140" fill="#000" opacity="0.6"/>
                <text x="24" y="920" fill="#e9d9a6" font-family="sans-serif" font-size="22">Test clip (placeholder)</text>
                """.formatted(picture));
        int y = 952;
        for (String line : PlaceholderSceneImages.wrap(PlaceholderSceneImages.escape(prompt), 88)) {
            if (y > 1010) break;
            svg.append("<text x=\"24\" y=\"").append(y).append("\" fill=\"#fff\" font-family=\"sans-serif\" font-size=\"18\">")
                    .append(line).append("</text>\n");
            y += 26;
        }
        svg.append("</svg>");
        return new Clip("image/svg+xml", svg.toString().getBytes(StandardCharsets.UTF_8));
    }
}
