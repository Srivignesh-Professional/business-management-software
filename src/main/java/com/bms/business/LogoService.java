package com.bms.business;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Validates by content (magic bytes + decodable), re-encodes (drops metadata) and fits into 256x256. */
@Service
public class LogoService {
  public record Logo(byte[] bytes, String type) {}
  public Logo process(MultipartFile f) throws IOException {
    byte[] raw = f.getBytes();
    if (raw.length > 1_048_576) throw new IllegalArgumentException("Logo must be 1 MB or smaller.");
    boolean png = raw.length > 8 && (raw[0] & 0xFF) == 0x89 && raw[1] == 'P' && raw[2] == 'N' && raw[3] == 'G';
    boolean jpg = raw.length > 3 && (raw[0] & 0xFF) == 0xFF && (raw[1] & 0xFF) == 0xD8 && (raw[2] & 0xFF) == 0xFF;
    if (!png && !jpg) throw new IllegalArgumentException("Logo must be a PNG or JPEG image.");
    BufferedImage img = ImageIO.read(new ByteArrayInputStream(raw));
    if (img == null) throw new IllegalArgumentException("Logo file could not be read as an image.");
    double k = Math.min(1.0, 256.0 / Math.max(img.getWidth(), img.getHeight()));
    int w = Math.max(1, (int) (img.getWidth() * k)), h = Math.max(1, (int) (img.getHeight() * k));
    BufferedImage out = new BufferedImage(w, h, png ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
    var g = out.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    g.drawImage(img, 0, 0, w, h, null); g.dispose();
    var bos = new ByteArrayOutputStream();
    ImageIO.write(out, png ? "png" : "jpg", bos);
    return new Logo(bos.toByteArray(), png ? "image/png" : "image/jpeg");
  }
}
