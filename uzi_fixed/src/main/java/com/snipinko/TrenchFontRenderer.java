// not rat bro XD
package com.snipinko;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.*;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

public class TrenchFontRenderer {

    
    public static final TrenchFontRenderer INSTANCE = new TrenchFontRenderer();

    
    private static final int ATLAS_W = 512, ATLAS_H = 512;
    private static final int FONT_SIZE = 16; 

    private int atlasTexId = -1;
    private int shaderProg = -1;
    private int uColorLoc  = -1;

    
    private static final class Glyph {
        float u0, v0, u1, v1;  
        float bitmapW, bitmapH; 
        float bearingX, bearingY; 
        float advance;          
    }

    private final Map<Character, Glyph> glyphs = new HashMap<>();
    private float lineHeight;
    private float ascent;       
    private boolean ready = false;

    private TrenchFontRenderer() {}

    
    
    

    public void init() {
        if (ready) return;
        try {
            Font javaFont = loadFont();
            buildAtlas(javaFont);
            buildShader();
            ready = true;
        } catch (Exception e) {
            System.err.println("[TrenchFont] init failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Font loadFont() throws Exception {
        try (InputStream is = TrenchFontRenderer.class.getResourceAsStream(
                "/assets/snipinko/fonts/poppins.ttf")) {
            if (is == null) throw new Exception("Font resource not found");
            Font base = Font.createFont(Font.TRUETYPE_FONT, is);
            return base.deriveFont(Font.PLAIN, FONT_SIZE);
        }
    }

    private void buildAtlas(Font font) {
        
        BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2tmp = tmp.createGraphics();
        g2tmp.setFont(font);
        FontRenderContext frc = g2tmp.getFontRenderContext();
        g2tmp.dispose();

        
        BufferedImage atlas = new BufferedImage(ATLAS_W, ATLAS_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = atlas.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(font);
        g2.setColor(Color.WHITE);

        java.awt.FontMetrics fm = g2.getFontMetrics();
        lineHeight = fm.getHeight();
        ascent     = fm.getAscent();

        int penX = 1, penY = 1;
        int rowH  = fm.getHeight() + 2;

        for (int c = 32; c < 127; c++) {
            char ch = (char) c;
            String s = String.valueOf(ch);

            Rectangle2D bounds = font.getStringBounds(s, frc);
            int charW = (int) Math.ceil(bounds.getWidth())  + 2;
            int charH = (int) Math.ceil(bounds.getHeight()) + 2;

            if (penX + charW > ATLAS_W) { penX = 1; penY += rowH; }
            if (penY + charH > ATLAS_H) break; 

            g2.drawString(s, penX - (float) bounds.getX(), penY - (float) bounds.getY());

            Glyph glyph = new Glyph();
            glyph.u0 = penX        / (float) ATLAS_W;
            glyph.v0 = penY        / (float) ATLAS_H;
            glyph.u1 = (penX + charW) / (float) ATLAS_W;
            glyph.v1 = (penY + charH) / (float) ATLAS_H;
            glyph.bitmapW  = charW;
            glyph.bitmapH  = charH;
            glyph.bearingX = (float) bounds.getX();
            glyph.bearingY = (float) bounds.getY();
            glyph.advance  = fm.charWidth(ch);
            glyphs.put(ch, glyph);

            penX += charW + 1;
        }
        g2.dispose();

        
        int[] pixels = new int[ATLAS_W * ATLAS_H];
        atlas.getRGB(0, 0, ATLAS_W, ATLAS_H, pixels, 0, ATLAS_W);

        ByteBuffer buf = BufferUtils.createByteBuffer(ATLAS_W * ATLAS_H * 4);
        for (int px : pixels) {
            buf.put((byte)((px >> 16) & 0xFF)); 
            buf.put((byte)((px >>  8) & 0xFF)); 
            buf.put((byte)( px        & 0xFF)); 
            buf.put((byte)((px >> 24) & 0xFF)); 
        }
        buf.flip();

        IntBuffer ids = BufferUtils.createIntBuffer(1);
        GL11.glGenTextures(ids);
        atlasTexId = ids.get(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlasTexId);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, ATLAS_W, ATLAS_H,
                0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    

    private static final String VERT_SRC =
        "#version 120\n" +
        "void main() {\n" +
        "    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n" +
        "    gl_TexCoord[0] = gl_MultiTexCoord0;\n" +
        "}\n";

    
    private static final String FRAG_SRC =
        "#version 120\n" +
        "uniform sampler2D uAtlas;\n" +
        "uniform vec4 uColor;\n" +
        "void main() {\n" +
        "    float alpha = texture2D(uAtlas, gl_TexCoord[0].xy).a;\n" +
        "    gl_FragColor = vec4(uColor.rgb, uColor.a * alpha);\n" +
        "}\n";

    private void buildShader() {
        int vert = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(vert, VERT_SRC);
        GL20.glCompileShader(vert);
        checkShader(vert, "vert");

        int frag = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        GL20.glShaderSource(frag, FRAG_SRC);
        GL20.glCompileShader(frag);
        checkShader(frag, "frag");

        shaderProg = GL20.glCreateProgram();
        GL20.glAttachShader(shaderProg, vert);
        GL20.glAttachShader(shaderProg, frag);
        GL20.glLinkProgram(shaderProg);
        GL20.glDeleteShader(vert);
        GL20.glDeleteShader(frag);

        uColorLoc = GL20.glGetUniformLocation(shaderProg, "uColor");
    }

    private static void checkShader(int id, String tag) {
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE)
            System.err.println("[TrenchFont] " + tag + " error: " + GL20.glGetShaderInfoLog(id, 512));
    }

    
    
    

    
    public float getStringWidth(String text) {
        if (!ready) return Minecraft.getMinecraft().fontRendererObj.getStringWidth(text);
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            
            char c = text.charAt(i);
            if (c == '\u00a7') { i++; continue; }
            Glyph g = glyphs.get(c);
            if (g != null) w += g.advance;
        }
        return w;
    }

    public float getLineHeight() { return ready ? lineHeight : 8; }
    public boolean isReady() { return ready; }

    
    public void drawString(String text, float x, float y, int argb, float scale) {
        if (!ready) {
            
            Minecraft mc = Minecraft.getMinecraft();
            mc.fontRendererObj.drawStringWithShadow(stripCodes(text), (int) x, (int) y, argb);
            return;
        }

        float a = ((argb >> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >>  8) & 0xFF) / 255f;
        float b = ( argb        & 0xFF) / 255f;

        
        int prevTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        
        GL20.glUseProgram(shaderProg);
        GL20.glUniform1i(GL20.glGetUniformLocation(shaderProg, "uAtlas"), 0);

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(atlasTexId);

        
        
        
        float yOffset = ascent * scale;

        
        GL20.glUniform4f(uColorLoc, 0f, 0f, 0f, a * 0.4f);
        renderGlyphs(text, x + scale, y + scale, yOffset, scale);

        
        GL20.glUniform4f(uColorLoc, r, g, b, a);
        renderGlyphs(text, x, y, yOffset, scale);

        
        GlStateManager.bindTexture(prevTexture);
        GlStateManager.enableAlpha();
        GlStateManager.resetColor();
        GL20.glUseProgram(0);
    }

    
    private void renderGlyphs(String text, float x, float y, float yOffset, float scale) {
        float penX = x;

        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7') { i++; continue; }
            Glyph glyph = glyphs.get(c);
            if (glyph == null) { penX += 4 * scale; continue; }

            float gx = penX + glyph.bearingX * scale;
            
            
            
            float gy = y + yOffset + glyph.bearingY * scale;
            float gw = glyph.bitmapW * scale;
            float gh = glyph.bitmapH * scale;

            GL11.glTexCoord2f(glyph.u0, glyph.v0); GL11.glVertex2f(gx,      gy);
            GL11.glTexCoord2f(glyph.u0, glyph.v1); GL11.glVertex2f(gx,      gy + gh);
            GL11.glTexCoord2f(glyph.u1, glyph.v1); GL11.glVertex2f(gx + gw, gy + gh);
            GL11.glTexCoord2f(glyph.u1, glyph.v0); GL11.glVertex2f(gx + gw, gy);

            penX += glyph.advance * scale;
        }
        GL11.glEnd();
    }

    
    private static String stripCodes(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\u00a7') { i++; continue; }
            sb.append(s.charAt(i));
        }
        return sb.toString();
    }
}
