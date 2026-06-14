// not rat bro XD
package myau.util.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.opengl.*;

public class ItemOutlineShader {

    private static final Minecraft mc = Minecraft.getMinecraft();

    private static final String VERTEX =
        "#version 120\n" +
        "varying vec2 uv;\n" +
        "void main() {\n" +
        "    uv = gl_MultiTexCoord0.xy;\n" +
        "    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n" +
        "}";

    private static final String SILHOUETTE_FRAG =
        "#version 120\n" +
        "uniform sampler2D texture;\n" +
        "varying vec2 uv;\n" +
        "void main() {\n" +
        "    float a = texture2D(texture, uv).a;\n" +
        "    if (a < 0.1) discard;\n" +
        "    gl_FragColor = vec4(1.0, 1.0, 1.0, 1.0);\n" +
        "}";

    private static final String OUTLINE_FRAG =
        "#version 120\n" +
        "uniform sampler2D texture;\n" +
        "uniform vec2 texelSize;\n" +
        "uniform float outline_width;\n" +
        "uniform vec4 outlineColor;\n" +
        "varying vec2 uv;\n" +
        "void main() {\n" +
        "    if (texture2D(texture, uv).a > 0.5) discard;\n" +
        "    bool border = false;\n" +
        "    for (float x = -outline_width; x <= outline_width; x++) {\n" +
        "        for (float y = -outline_width; y <= outline_width; y++) {\n" +
        "            if (texture2D(texture, uv + vec2(x, y) * texelSize).a > 0.5) {\n" +
        "                border = true;\n" +
        "            }\n" +
        "        }\n" +
        "    }\n" +
        "    if (!border) discard;\n" +
        "    gl_FragColor = outlineColor;\n" +
        "}";

    // ── Glow: separable two-pass Gaussian ────────────────────────────────────
    // Pass H: 1D horizontal blur of the silhouette into an intermediate FBO.
    // Pass V: 1D vertical blur of that result onto the screen.
    // Cost: O(2 * (2r+1)) vs the naive O((2r+1)²) — ~40x faster at radius 20.
    // The item pixels themselves are not discarded here so both passes accumulate
    // the full Gaussian envelope; the final composite step uses additive blending
    // so the glow only brightens (never darkens) the underlying scene.
    // Separable Gaussian with adaptive step: loop iters = ceil(radius/step) * 2 + 1,
    // capped at ~16 regardless of radius. Quality stays high because the texel
    // size is scaled by the step, so linear filtering covers the skipped texels.
    // Fixed 9-tap separable Gaussian — O(9) per pixel, radius only scales spread
    private static final String GLOW_H_FRAG =
        "#version 120\n" +
        "uniform sampler2D texture;\n" +
        "uniform vec2 texelSize;\n" +
        "uniform float glow_radius;\n" +
        "varying vec2 uv;\n" +
        "void main() {\n" +
        "    float w[5]; w[0]=0.227; w[1]=0.194; w[2]=0.121; w[3]=0.054; w[4]=0.016;\n" +
        "    float total = texture2D(texture, uv).a * w[0];\n" +
        "    float r = glow_radius;\n" +
        "    total += texture2D(texture, uv + vec2( r*0.25*texelSize.x, 0.0)).a*w[1];\n" +
        "    total += texture2D(texture, uv + vec2(-r*0.25*texelSize.x, 0.0)).a*w[1];\n" +
        "    total += texture2D(texture, uv + vec2( r*0.50*texelSize.x, 0.0)).a*w[2];\n" +
        "    total += texture2D(texture, uv + vec2(-r*0.50*texelSize.x, 0.0)).a*w[2];\n" +
        "    total += texture2D(texture, uv + vec2( r*0.75*texelSize.x, 0.0)).a*w[3];\n" +
        "    total += texture2D(texture, uv + vec2(-r*0.75*texelSize.x, 0.0)).a*w[3];\n" +
        "    total += texture2D(texture, uv + vec2( r*1.00*texelSize.x, 0.0)).a*w[4];\n" +
        "    total += texture2D(texture, uv + vec2(-r*1.00*texelSize.x, 0.0)).a*w[4];\n" +
        "    gl_FragColor = vec4(1.0, 1.0, 1.0, clamp(total, 0.0, 1.0));\n" +
        "}";

    private static final String GLOW_V_FRAG =
        "#version 120\n" +
        "uniform sampler2D blurred;\n" +
        "uniform sampler2D silhouette;\n" +
        "uniform vec2 texelSize;\n" +
        "uniform float glow_radius;\n" +
        "uniform vec4 glowColor;\n" +
        "varying vec2 uv;\n" +
        "void main() {\n" +
        "    if (texture2D(silhouette, uv).a > 0.5) discard;\n" +
        "    float w[5]; w[0]=0.227; w[1]=0.194; w[2]=0.121; w[3]=0.054; w[4]=0.016;\n" +
        "    float r = glow_radius;\n" +
        "    float total = texture2D(blurred, uv).a * w[0];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0,  r*0.25*texelSize.y)).a*w[1];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0, -r*0.25*texelSize.y)).a*w[1];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0,  r*0.50*texelSize.y)).a*w[2];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0, -r*0.50*texelSize.y)).a*w[2];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0,  r*0.75*texelSize.y)).a*w[3];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0, -r*0.75*texelSize.y)).a*w[3];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0,  r*1.00*texelSize.y)).a*w[4];\n" +
        "    total += texture2D(blurred, uv + vec2(0.0, -r*1.00*texelSize.y)).a*w[4];\n" +
        "    float alpha = clamp(total * 2.2, 0.0, 1.0);\n" +
        "    if (alpha < 0.01) discard;\n" +
        "    gl_FragColor = vec4(glowColor.rgb, glowColor.a * alpha);\n" +
        "}";

    private static int silhouetteProgram = -1;
    private static int outlineProgram    = -1;
    private static int glowHProgram      = -1;  // horizontal pass
    private static int glowVProgram      = -1;  // vertical pass

    // Cached uniform locations — looked up once at init, not every frame
    private static int u_sil_texture    = -1;
    private static int u_out_texture    = -1;
    private static int u_out_texelSize  = -1;
    private static int u_out_width      = -1;
    private static int u_out_color      = -1;
    // H-pass uniforms
    private static int u_glowH_texture   = -1;
    private static int u_glowH_texelSize = -1;
    private static int u_glowH_radius    = -1;
    // V-pass uniforms
    private static int u_glowV_blurred   = -1;
    private static int u_glowV_sil       = -1;
    private static int u_glowV_texelSize = -1;
    private static int u_glowV_radius    = -1;
    private static int u_glowV_color     = -1;
    // Intermediate FBO for H-pass result
    private static Framebuffer glowHFBO  = null;

    private static Framebuffer silhouetteFBO = null;
    private static boolean active = false;

    public static boolean isActive() { return active; }

    public static void begin() {
        init();
        ensureFBO();
        active = true;

        silhouetteFBO.framebufferClear();
        silhouetteFBO.bindFramebuffer(true);

        GL20.glUseProgram(silhouetteProgram);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL20.glUniform1i(u_sil_texture, 0);
    }

    public static void end(int argb, float width) {
        end(argb, width, false, 8f);
    }

    /** Full end: hard outline + optional soft glow bloom. */
    public static void end(int argb, float width, boolean glowEnabled, float glowRadius) {
        float a = ((argb >> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >>  8) & 0xFF) / 255f;
        float b = ( argb        & 0xFF) / 255f;

        if (!active) return;
        active = false;

        GL20.glUseProgram(0);
        mc.getFramebuffer().bindFramebuffer(true);

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix(); GL11.glLoadIdentity();
        GL11.glOrtho(0, 1, 1, 0, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix(); GL11.glLoadIdentity();

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, silhouetteFBO.framebufferTexture);

        // ── Pass 1: separable Gaussian glow (drawn first so outline sits on top) ─
        if (glowEnabled && glowHProgram > 0 && glowVProgram > 0) {
            float rad = Math.max(1f, glowRadius);
            float tw = 1f / mc.displayWidth, th = 1f / mc.displayHeight;

            // Half-resolution H-pass FBO — glow is blurry so nobody sees the halving,
            // but it cuts pixel count by 4x for a big perf win.
            int hw = Math.max(1, mc.displayWidth / 2), hh = Math.max(1, mc.displayHeight / 2);
            if (glowHFBO == null || glowHFBO.framebufferWidth != hw
                    || glowHFBO.framebufferHeight != hh) {
                if (glowHFBO != null) glowHFBO.deleteFramebuffer();
                glowHFBO = new Framebuffer(hw, hh, false);
            }

            // H-pass: horizontal blur of silhouette → glowHFBO
            glowHFBO.framebufferClear();
            glowHFBO.bindFramebuffer(true);
            GL11.glDisable(GL11.GL_BLEND);
            GL20.glUseProgram(glowHProgram);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, silhouetteFBO.framebufferTexture);
            GL20.glUniform1i(u_glowH_texture, 0);
            GL20.glUniform2f(u_glowH_texelSize, 1f / mc.displayWidth, 1f / mc.displayHeight);
            GL20.glUniform1f(u_glowH_radius, rad);
            drawQuad();
            GL20.glUseProgram(0);

            // V-pass: vertical blur of H-pass + composite onto main FB
            mc.getFramebuffer().bindFramebuffer(true);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE); // additive for bloom
            GL20.glUseProgram(glowVProgram);
            // texture unit 0 = H-pass result, unit 1 = original silhouette
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, glowHFBO.framebufferTexture);
            GL20.glUniform1i(u_glowV_blurred, 0);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, silhouetteFBO.framebufferTexture);
            GL20.glUniform1i(u_glowV_sil, 1);
            GL13.glActiveTexture(GL13.GL_TEXTURE0); // reset active unit
            GL20.glUniform2f(u_glowV_texelSize, tw, th);
            GL20.glUniform1f(u_glowV_radius, rad);
            GL20.glUniform4f(u_glowV_color, r, g, b, a);
            drawQuad();
            GL20.glUseProgram(0);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            // rebind silhouette for the outline pass that follows
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, silhouetteFBO.framebufferTexture);
        }

        // ── Pass 2: hard outline (always drawn) ──────────────────────────────
        GL20.glUseProgram(outlineProgram);
        GL20.glUniform1i(u_out_texture, 0);
        GL20.glUniform2f(u_out_texelSize, 1f / mc.displayWidth, 1f / mc.displayHeight);
        GL20.glUniform1f(u_out_width, width);
        GL20.glUniform4f(u_out_color, r, g, b, a);
        drawQuad();
        GL20.glUseProgram(0);

        GL11.glMatrixMode(GL11.GL_MODELVIEW);  GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_PROJECTION); GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopAttrib();
    }

    private static void init() {
        if (silhouetteProgram != -1) return;
        silhouetteProgram = buildProgram(VERTEX, SILHOUETTE_FRAG, "Silhouette");
        outlineProgram    = buildProgram(VERTEX, OUTLINE_FRAG,    "Outline");
        glowHProgram      = buildProgram(VERTEX, GLOW_H_FRAG, "GlowH");
        glowVProgram      = buildProgram(VERTEX, GLOW_V_FRAG, "GlowV");

        // Cache all uniform locations here — never call glGetUniformLocation in hot path
        u_sil_texture    = GL20.glGetUniformLocation(silhouetteProgram, "texture");
        u_out_texture    = GL20.glGetUniformLocation(outlineProgram,    "texture");
        u_out_texelSize  = GL20.glGetUniformLocation(outlineProgram,    "texelSize");
        u_out_width      = GL20.glGetUniformLocation(outlineProgram,    "outline_width");
        u_out_color      = GL20.glGetUniformLocation(outlineProgram,    "outlineColor");
        u_glowH_texture  = GL20.glGetUniformLocation(glowHProgram,      "texture");
        u_glowH_texelSize= GL20.glGetUniformLocation(glowHProgram,      "texelSize");
        u_glowH_radius   = GL20.glGetUniformLocation(glowHProgram,      "glow_radius");
        u_glowV_blurred  = GL20.glGetUniformLocation(glowVProgram,      "blurred");
        u_glowV_sil      = GL20.glGetUniformLocation(glowVProgram,      "silhouette");
        u_glowV_texelSize= GL20.glGetUniformLocation(glowVProgram,      "texelSize");
        u_glowV_radius   = GL20.glGetUniformLocation(glowVProgram,      "glow_radius");
        u_glowV_color    = GL20.glGetUniformLocation(glowVProgram,      "glowColor");
    }

    private static void ensureFBO() {
        int w = mc.displayWidth, h = mc.displayHeight;
        if (silhouetteFBO != null
                && silhouetteFBO.framebufferWidth  == w
                && silhouetteFBO.framebufferHeight == h) return;
        if (silhouetteFBO != null) silhouetteFBO.deleteFramebuffer();
        silhouetteFBO = new Framebuffer(w, h, true);
        // After FBO resize, uniform locations stay valid (same programs)
    }

    private static void drawQuad() {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 1); GL11.glVertex2f(0, 0);
        GL11.glTexCoord2f(0, 0); GL11.glVertex2f(0, 1);
        GL11.glTexCoord2f(1, 0); GL11.glVertex2f(1, 1);
        GL11.glTexCoord2f(1, 1); GL11.glVertex2f(1, 0);
        GL11.glEnd();
    }

    private static int buildProgram(String vert, String frag, String name) {
        int v = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(v, vert);
        GL20.glCompileShader(v);
        if (GL20.glGetShaderi(v, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE)
            System.err.println("[ItemOutlineShader/" + name + "] Vert: " + GL20.glGetShaderInfoLog(v, 512));

        int f = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        GL20.glShaderSource(f, frag);
        GL20.glCompileShader(f);
        if (GL20.glGetShaderi(f, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE)
            System.err.println("[ItemOutlineShader/" + name + "] Frag: " + GL20.glGetShaderInfoLog(f, 512));

        int prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, v);
        GL20.glAttachShader(prog, f);
        GL20.glLinkProgram(prog);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
            System.err.println("[ItemOutlineShader/" + name + "] Link: " + GL20.glGetProgramInfoLog(prog, 512));

        GL20.glDetachShader(prog, v); GL20.glDeleteShader(v);
        GL20.glDetachShader(prog, f); GL20.glDeleteShader(f);
        return prog;
    }
}
