// not rat bro XD
package myau.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

public class RoundedUtils {

    // ── SDF shader — screen-space 2D GUI overlay only ────────────────────────
    private static int shaderProgram = -1;

    private static final String VERT =
        "#version 120\nvoid main(){gl_Position=gl_ModelViewProjectionMatrix*gl_Vertex;}";

    private static final String FRAG =
        "#version 120\n" +
        "uniform vec2 location,rectSize;uniform float radius;uniform vec4 color;\n" +
        "void main(){\n" +
        "  vec2 center=location+rectSize*0.5;\n" +
        "  vec2 d=abs(gl_FragCoord.xy-center)-rectSize*0.5+radius;\n" +
        "  float dist=length(max(d,0.0))-radius;\n" +
        "  float a=color.a*(1.0-smoothstep(-1.0,1.0,dist));\n" +
        "  if(a<=0.0)discard;\n" +
        "  gl_FragColor=vec4(color.rgb,a);\n" +
        "}";

    /**
     * SDF rounded rect — overlay rendering only (RenderGameOverlayEvent).
     * Saves and restores ALL changed GL state via GlStateManager.
     */
    public static void drawRound(float x, float y, float w, float h, float radius, int color) {
        if (shaderProgram == -1) shaderProgram = buildShader();
        if (shaderProgram == 0) { drawRoundedRect(x, y, w, h, radius, color); return; }

        // Save state
        boolean wasBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean wasTex   = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        ScaledResolution sr = new ScaledResolution(Minecraft.getMinecraft());
        int f  = sr.getScaleFactor();
        int dh = Minecraft.getMinecraft().displayHeight;

        GL20.glUseProgram(shaderProgram);
        GL20.glUniform2f(GL20.glGetUniformLocation(shaderProgram,"location"), x*f, dh-(y+h)*f);
        GL20.glUniform2f(GL20.glGetUniformLocation(shaderProgram,"rectSize"), w*f, h*f);
        GL20.glUniform1f(GL20.glGetUniformLocation(shaderProgram,"radius"),   radius*f);
        float a=((color>>24)&0xFF)/255f,r=((color>>16)&0xFF)/255f,
              g=((color>>8)&0xFF)/255f, b=(color&0xFF)/255f;
        GL20.glUniform4f(GL20.glGetUniformLocation(shaderProgram,"color"),r,g,b,a);

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x,y); GL11.glVertex2f(x,y+h);
        GL11.glVertex2f(x+w,y+h); GL11.glVertex2f(x+w,y);
        GL11.glEnd();

        GL20.glUseProgram(0);

        // Restore state exactly as we found it
        if (wasTex) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
        if (!wasBlend) GlStateManager.disableBlend();
        GlStateManager.resetColor();
    }

    /**
     * Triangle-fan rounded rect.
     * Saves and restores blend state — leaves everything else as it was.
     */
    public static void drawRoundedRect(float x, float y, float w, float h, float radius, int color) {
        // Save blend state — we need it on for drawing but must restore to what caller had
        boolean wasBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean wasTex   = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);

        float r=((color>>16)&0xFF)/255f, g=((color>>8)&0xFF)/255f,
              b=(color&0xFF)/255f,        a=((color>>24)&0xFF)/255f;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        GL11.glColor4f(r, g, b, a);

        if (radius <= 0f) {
            quad(x, y, x+w, y+h);
        } else {
            quad(x+radius, y, x+w-radius, y+h);
            quad(x, y+radius, x+radius, y+h-radius);
            quad(x+w-radius, y+radius, x+w, y+h-radius);
            corner(x+radius,   y+radius,   radius, 180, 270);
            corner(x+w-radius, y+radius,   radius, 270, 360);
            corner(x+radius,   y+h-radius, radius,  90, 180);
            corner(x+w-radius, y+h-radius, radius,   0,  90);
        }

        // Restore state
        if (wasTex) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
        if (!wasBlend) GlStateManager.disableBlend();
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    public static void drawRectRaw(float x1, float y1, float x2, float y2, int color) {
        drawRoundedRect(x1, y1, x2-x1, y2-y1, 0f, color);
    }

    // ── Private geometry ──────────────────────────────────────────────────────

    private static void quad(float x1,float y1,float x2,float y2){
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1,y1);GL11.glVertex2f(x2,y1);
        GL11.glVertex2f(x2,y2);GL11.glVertex2f(x1,y2);
        GL11.glEnd();
    }

    private static void corner(float cx,float cy,float r,int s,int e){
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(cx,cy);
        for(int i=s;i<=e;i+=5){
            double a=Math.toRadians(i);
            GL11.glVertex2f(cx+(float)(Math.cos(a)*r),cy+(float)(Math.sin(a)*r));
        }
        GL11.glEnd();
    }

    private static int buildShader(){
        int v=GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(v,VERT);GL20.glCompileShader(v);
        if(GL20.glGetShaderi(v,GL20.GL_COMPILE_STATUS)==GL11.GL_FALSE){
            System.err.println("[RoundedUtils] Vert: "+GL20.glGetShaderInfoLog(v,512));return 0;}
        int f=GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        GL20.glShaderSource(f,FRAG);GL20.glCompileShader(f);
        if(GL20.glGetShaderi(f,GL20.GL_COMPILE_STATUS)==GL11.GL_FALSE){
            System.err.println("[RoundedUtils] Frag: "+GL20.glGetShaderInfoLog(f,512));return 0;}
        int p=GL20.glCreateProgram();
        GL20.glAttachShader(p,v);GL20.glAttachShader(p,f);GL20.glLinkProgram(p);
        GL20.glDetachShader(p,v);GL20.glDeleteShader(v);
        GL20.glDetachShader(p,f);GL20.glDeleteShader(f);
        if(GL20.glGetProgrami(p,GL20.GL_LINK_STATUS)==GL11.GL_FALSE){
            System.err.println("[RoundedUtils] Link: "+GL20.glGetProgramInfoLog(p,512));return 0;}
        return p;
    }

    public static void drawOutlineRect(float v,float v1,float v2,float v3,float v4,int i,int rgb){}
}
