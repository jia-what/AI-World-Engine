package com.aiworldengine.modules.user.application;

import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.store.ShortLivedStore;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.CubicCurve2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;

/** Four characters in a picture. The answer stays on the server and can be tried once. */
@Service
public class CaptchaService {
    static final String KEY = "captcha:";
    private static final Duration LIFE = Duration.ofMinutes(5);
    /** Without those that look alike, such as 0 and O or 1 and I. */
    private static final String CHARACTERS = "ACDEFHJKMNPRTUVWXY34679";
    private static final int LENGTH = 4;
    private static final int WIDTH = 264;
    private static final int HEIGHT = 92;
    private static final Color[] INKS = {new Color(0x8a3020), new Color(0x24435c), new Color(0x46692c), new Color(0x6b3f73)};

    private final SecureRandom random = new SecureRandom();
    private final ShortLivedStore store;

    public CaptchaService(ShortLivedStore store) {
        this.store = store;
    }

    /** @param image a data URL */
    public record Captcha(String id, String image) {
    }

    public Captcha create() {
        var answer = new StringBuilder();
        for (int i = 0; i < LENGTH; i++) {
            answer.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
        }
        String id = UUID.randomUUID().toString();
        store.put(KEY + id, answer.toString(), LIFE);
        return new Captcha(id, "data:image/png;base64," + Base64.getEncoder().encodeToString(draw(answer.toString())));
    }

    public void check(String id, String answer) {
        String right = store.take(KEY + id);
        if (right == null) {
            throw new BusinessException("CAPTCHA_WRONG", "图形验证码过期了，请填新的一张");
        }
        if (!right.equalsIgnoreCase(answer.strip())) {
            throw new BusinessException("CAPTCHA_WRONG", "图形验证码不对，请填新的一张");
        }
    }

    private byte[] draw(String text) {
        var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D pen = image.createGraphics();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setColor(new Color(0xfffaf0));
        pen.fillRect(0, 0, WIDTH, HEIGHT);
        for (int i = 0; i < 90; i++) {
            pen.setColor(faint());
            int size = 2 + random.nextInt(5);
            pen.fillOval(random.nextInt(WIDTH), random.nextInt(HEIGHT), size, size);
        }
        pen.setFont(new Font(Font.SERIF, Font.BOLD, 62));
        var metrics = pen.getFontMetrics();
        int room = (WIDTH - 32) / LENGTH;
        for (int i = 0; i < LENGTH; i++) {
            String letter = text.substring(i, i + 1);
            var place = new AffineTransform();
            place.translate(16 + room * (i + 0.5) + between(-5, 5), HEIGHT / 2.0 + between(-7, 7));
            place.rotate(between(-0.42, 0.42));
            place.shear(between(-0.25, 0.25), 0);
            pen.setColor(INKS[random.nextInt(INKS.length)]);
            pen.fill(place.createTransformedShape(pen.getFont().createGlyphVector(pen.getFontRenderContext(), letter)
                    .getOutline(-metrics.stringWidth(letter) / 2f, metrics.getAscent() / 2f - 6)));
        }
        pen.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            pen.setColor(INKS[random.nextInt(INKS.length)]);
            pen.draw(new CubicCurve2D.Double(0, between(10, HEIGHT - 10), WIDTH * 0.3, between(0, HEIGHT),
                    WIDTH * 0.7, between(0, HEIGHT), WIDTH, between(10, HEIGHT - 10)));
        }
        pen.dispose();
        try (var out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private Color faint() {
        Color ink = INKS[random.nextInt(INKS.length)];
        return new Color(ink.getRed(), ink.getGreen(), ink.getBlue(), 70);
    }

    private double between(double low, double high) {
        return low + random.nextDouble() * (high - low);
    }
}
