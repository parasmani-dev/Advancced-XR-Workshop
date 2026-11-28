package dev.parasmani.solarsystem;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.*;
import com.google.ar.core.*;
import com.google.ar.core.exceptions.CameraNotAvailableException;
import com.google.ar.core.exceptions.NotTrackingException;
import java.io.*;
import java.nio.FloatBuffer;
import java.util.concurrent.atomic.AtomicReference;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import static android.opengl.GLES20.*;

final class SolarArRenderer implements GLSurfaceView.Renderer {
    static final String[] NAMES = {"Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune"};
    static final String[] FACTS = {
        "Smallest planet · Rocky surface", "Thick atmosphere · Hottest planet", "Our home · Liquid water and one Moon",
        "The red planet · Rocky desert", "Largest planet · Gas giant", "Gas giant · Icy rings", "Ice giant · Tilted rotation", "Ice giant · Outermost planet"
    };
    private static final float[] ORBITS = {.11f,.155f,.205f,.25f,.33f,.415f,.50f,.59f};
    private static final float[] RADII = {.011f,.018f,.020f,.014f,.043f,.037f,.027f,.026f};
    private static final float[] SPEEDS = {35,26,20,16,8,6,4,3};
    private static final float[] PHASES = {20,100,190,270,40,150,240,310};
    private final SolarArActivity activity;
    private final SolarArMesh sphere = SolarArMesh.create(false), rings = SolarArMesh.create(true);
    private final FloatBuffer quad = SolarArMesh.floats(-1,-1, 1,-1, -1,1, 1,1);
    private final FloatBuffer cameraUv = SolarArMesh.floats(0,0, 0,0, 0,0, 0,0);
    private final FloatBuffer circle;
    private final AtomicReference<float[]> pendingTap = new AtomicReference<>();
    private final float[] root = new float[16], model = new float[16], view = new float[16], projection = new float[16],
        mv = new float[16], mvp = new float[16], light = new float[4];
    private final int[] textures = new int[10];
    volatile Session session;
    volatile int selected = -1;
    volatile float scale = .65f;
    volatile boolean paused;
    private Anchor anchor;
    private int width = 1, height = 1, cameraProgram, meshProgram, lineProgram, cameraTexture;
    private String previous;
    private long lastFrame;
    private double seconds;

    SolarArRenderer(SolarArActivity activity) {
        this.activity = activity;
        float[] points = new float[128 * 3];
        for (int i = 0; i < 128; i++) {
            double angle = i * Math.PI * 2 / 128;
            points[i * 3] = (float)Math.cos(angle);
            points[i * 3 + 2] = (float)Math.sin(angle);
        }
        circle = SolarArMesh.floats(points);
    }

    void tap(float x, float y) { pendingTap.set(new float[]{x, y}); }
    void resetPlacement() {
        if (anchor != null) { anchor.detach(); anchor = null; }
        pendingTap.set(null);
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        cameraProgram = program(
            "attribute vec2 pos,uv; varying mediump vec2 coord; void main(){coord=uv;gl_Position=vec4(pos,0.,1.);}",
            "#extension GL_OES_EGL_image_external : require\nprecision mediump float; uniform samplerExternalOES image; varying mediump vec2 coord;void main(){gl_FragColor=texture2D(image,coord);}");
        meshProgram = program(
            "attribute vec3 pos;attribute vec2 uv;uniform mat4 mvp,model;varying mediump vec2 coord;varying mediump vec3 norm,world;void main(){coord=uv;norm=mat3(model)*pos;world=(model*vec4(pos,1.)).xyz;gl_Position=mvp*vec4(pos,1.);}",
            "precision mediump float;uniform sampler2D image;uniform vec3 light;uniform float emission,ring;varying mediump vec2 coord;varying mediump vec3 norm,world;void main(){"
            + "if(ring>.5){float band=.7+.16*sin(coord.x*115.)+.08*sin(coord.x*38.);float division=(coord.x-.54)*45.;float gap=1.-.7*exp(-division*division);gl_FragColor=vec4(vec3(.82,.73,.55)*band,.78*gap);return;}"
            + "vec3 c=texture2D(image,coord).rgb;float lit=.27+.8*max(0.,dot(normalize(norm),normalize(light-world)));gl_FragColor=vec4(c*mix(lit,1.15,emission),1.);}");
        lineProgram = program("attribute vec3 pos;uniform mat4 mvp;void main(){gl_Position=mvp*vec4(pos,1.);}",
            "precision mediump float;uniform vec4 color;void main(){gl_FragColor=color;}");
        cameraTexture = texture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES);
        textures[0] = load("sun.jpg");
        for (int i = 0; i < NAMES.length; i++) textures[i + 1] = load(NAMES[i].toLowerCase(java.util.Locale.ROOT) + ".jpg");
        textures[9] = load("satellites/moon.jpg");
        glClearColor(.03f,.06f,.09f,1);
    }

    @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
        width = w; height = h; glViewport(0,0,w,h);
    }

    @Override public void onDrawFrame(GL10 gl) {
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        Session current = session;
        if (current == null) { lastFrame = 0; return; }
        try {
            current.setDisplayGeometry(activity.getWindowManager().getDefaultDisplay().getRotation(), width, height);
            current.setCameraTextureName(cameraTexture);
            Frame frame = current.update();
            if (frame.getTimestamp() == 0) return;
            background(frame);
            Camera camera = frame.getCamera();
            if (camera.getTrackingState() != TrackingState.TRACKING) {
                lastFrame = 0;
                pendingTap.set(null);
                status("Move slowly in a well-lit area to find a surface."); return;
            }
            long now = frame.getTimestamp();
            if (lastFrame != 0 && !paused) seconds += Math.max(0, Math.min((now - lastFrame) * 1e-9, .1));
            lastFrame = now;
            camera.getProjectionMatrix(projection,0,.02f,50f);
            camera.getViewMatrix(view,0);
            float[] tap = pendingTap.getAndSet(null);
            if (anchor != null && anchor.getTrackingState() == TrackingState.STOPPED) {
                anchor.detach();
                anchor = null;
            }
            if (tap != null && anchor == null) {
                HitResult hit = surfaceHit(frame, tap[0], tap[1]);
                if (hit != null) anchor = hit.createAnchor();
            }
            if (anchor == null) {
                HitResult target = surfaceHit(frame, width * .5f, height * .48f);
                if (target == null) {
                    status("Scan a textured table or floor · Move your phone slowly.");
                } else {
                    status("Surface found · Tap the target to place your solar system.");
                    target.getHitPose().toMatrix(model,0);
                    Matrix.translateM(model,0,0,.003f,0);
                    Matrix.scaleM(model,0,.04f,.04f,.04f);
                    line(.6f,1f,.86f,.95f);
                }
                return;
            }
            if (anchor.getTrackingState() != TrackingState.TRACKING) {
                status("Tracking paused · Move back toward the placed model."); return;
            }
            status("Placed in your room · Walk around to explore.");
            anchor.getPose().toMatrix(root,0);
            float userScale = scale;
            Matrix.scaleM(root,0,userScale,userScale,userScale);
            Matrix.multiplyMV(light,0,root,0,new float[]{0,.09f,0,1},0);
            glEnable(GL_DEPTH_TEST);
            int planet = selected;
            if (planet < 0) drawSystem();
            else drawPlanet(planet);
        } catch (NotTrackingException error) {
            status("Tracking changed · Scan the surface and tap again.");
        } catch (CameraNotAvailableException error) {
            session = null;
            activity.serviceError("Camera unavailable · Close other camera apps, then tap Retry.");
        } catch (com.google.ar.core.exceptions.SessionPausedException ignored) {
            // The UI lifecycle is stopping the session.
        } catch (com.google.ar.core.exceptions.FatalException error) {
            android.util.Log.w("SolarAR", "ARCore frame update failed", error);
            session = null;
            activity.serviceError("The AR service stopped · Tap Retry to start a new session.");
        }
    }

    private HitResult surfaceHit(Frame frame, float x, float y) {
        for (HitResult hit : frame.hitTest(x, y)) {
            Trackable trackable = hit.getTrackable();
            if (trackable instanceof Plane) {
                Plane plane = (Plane)trackable;
                if (plane.getTrackingState() == TrackingState.TRACKING
                        && plane.getType() == Plane.Type.HORIZONTAL_UPWARD_FACING
                        && plane.isPoseInPolygon(hit.getHitPose())) return hit;
            }
        }
        return null;
    }

    private void drawSystem() {
        for (float orbit : ORBITS) {
            System.arraycopy(root,0,model,0,16);
            Matrix.translateM(model,0,0,.09f,0);
            Matrix.scaleM(model,0,orbit,orbit,orbit);
            line(.48f,.78f,.86f,.38f);
        }
        globe(0,0,.09f,0,.063f,0,true);
        for (int i = 0; i < NAMES.length; i++) {
            double angle = Math.toRadians(PHASES[i] + seconds * SPEEDS[i]);
            float x = ORBITS[i] * (float)Math.cos(angle), z = ORBITS[i] * (float)Math.sin(angle);
            globe(i+1,x,.09f,z,RADII[i],i == 5 ? 26 : 5,false);
            if (i == 5) drawRings();
            if (i == 2) {
                double moon = seconds * 1.5;
                globe(9,x+.034f*(float)Math.cos(moon),.096f,z+.034f*(float)Math.sin(moon),.0055f,0,false);
            }
        }
    }

    private void drawPlanet(int planet) {
        // A directional light keeps the close-up readable independently of the tabletop Sun.
        Matrix.multiplyMV(light,0,root,0,new float[]{-.5f,1.2f,.7f,1},0);
        float radius = planet == 5 ? .12f : .17f;
        globe(planet+1,0,.28f,0,radius,planet == 5 ? 26 : 12,false);
        if (planet == 5) drawRings();
        if (planet == 2) {
            double moon = seconds * .35;
            globe(9,.27f*(float)Math.cos(moon),.30f,.27f*(float)Math.sin(moon),.043f,5,false);
        }
    }

    private void globe(int texture, float x, float y, float z, float radius, float tilt, boolean sun) {
        System.arraycopy(root,0,model,0,16);
        Matrix.translateM(model,0,x,y,z);
        Matrix.rotateM(model,0,tilt,0,0,1);
        Matrix.rotateM(model,0,(float)(seconds*12%360),0,1,0);
        Matrix.scaleM(model,0,radius,radius,radius);
        draw(sphere,textures[texture],sun,false);
    }

    private void drawRings() {
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false); draw(rings,textures[6],false,true); glDepthMask(true); glDisable(GL_BLEND);
    }

    private void status(String message) {
        if (!message.equals(previous)) { previous = message; activity.message(message); }
    }

    private void background(Frame frame) {
        quad.position(0); cameraUv.position(0);
        frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,quad,
            Coordinates2d.TEXTURE_NORMALIZED,cameraUv);
        glDisable(GL_DEPTH_TEST); glDepthMask(false);
        glUseProgram(cameraProgram);
        int pos = glGetAttribLocation(cameraProgram,"pos"), uv = glGetAttribLocation(cameraProgram,"uv");
        quad.position(0); cameraUv.position(0);
        glEnableVertexAttribArray(pos); glEnableVertexAttribArray(uv);
        glVertexAttribPointer(pos,2,GL_FLOAT,false,0,quad);
        glVertexAttribPointer(uv,2,GL_FLOAT,false,0,cameraUv);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,cameraTexture);
        glUniform1i(glGetUniformLocation(cameraProgram,"image"),0);
        glDrawArrays(GL_TRIANGLE_STRIP,0,4);
        glDisableVertexAttribArray(pos); glDisableVertexAttribArray(uv);
        glDepthMask(true);
    }

    private void matrices(int program) {
        Matrix.multiplyMM(mv,0,view,0,model,0);
        Matrix.multiplyMM(mvp,0,projection,0,mv,0);
        glUniformMatrix4fv(glGetUniformLocation(program,"mvp"),1,false,mvp,0);
    }

    private void line(float r, float g, float b, float a) {
        glUseProgram(lineProgram); matrices(lineProgram);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        glUniform4f(glGetUniformLocation(lineProgram,"color"),r,g,b,a);
        int pos = glGetAttribLocation(lineProgram,"pos");
        glEnableVertexAttribArray(pos); circle.position(0);
        glVertexAttribPointer(pos,3,GL_FLOAT,false,0,circle);
        glLineWidth(2); glDrawArrays(GL_LINE_LOOP,0,128);
        glDisableVertexAttribArray(pos); glDepthMask(true); glDisable(GL_BLEND);
    }

    private void draw(SolarArMesh mesh, int map, boolean sun, boolean ring) {
        glUseProgram(meshProgram); matrices(meshProgram);
        glUniformMatrix4fv(glGetUniformLocation(meshProgram,"model"),1,false,model,0);
        glUniform3f(glGetUniformLocation(meshProgram,"light"),light[0],light[1],light[2]);
        glUniform1f(glGetUniformLocation(meshProgram,"emission"),sun ? 1 : 0);
        glUniform1f(glGetUniformLocation(meshProgram,"ring"),ring ? 1 : 0);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D,map);
        glUniform1i(glGetUniformLocation(meshProgram,"image"),0);
        int pos = glGetAttribLocation(meshProgram,"pos"), uv = glGetAttribLocation(meshProgram,"uv");
        glEnableVertexAttribArray(pos); glEnableVertexAttribArray(uv);
        mesh.vertices.position(0); glVertexAttribPointer(pos,3,GL_FLOAT,false,20,mesh.vertices);
        mesh.vertices.position(3); glVertexAttribPointer(uv,2,GL_FLOAT,false,20,mesh.vertices);
        mesh.indices.position(0); glDrawElements(GL_TRIANGLES,mesh.count,GL_UNSIGNED_SHORT,mesh.indices);
        glDisableVertexAttribArray(pos); glDisableVertexAttribArray(uv);
    }

    private static int texture(int target) {
        int[] id = new int[1]; glGenTextures(1,id,0); glBindTexture(target,id[0]);
        glTexParameteri(target,GL_TEXTURE_MIN_FILTER,GL_LINEAR); glTexParameteri(target,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(target,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE); glTexParameteri(target,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        return id[0];
    }

    private int load(String file) {
        int id = texture(GL_TEXTURE_2D);
        try (InputStream input = activity.getAssets().open("textures/" + file)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false;
            options.inSampleSize = 2;
            Bitmap bitmap = BitmapFactory.decodeStream(input,null,options);
            if (bitmap == null) throw new IOException("Invalid image");
            GLUtils.texImage2D(GL_TEXTURE_2D,0,bitmap,0); bitmap.recycle();
        } catch (IOException error) { throw new IllegalStateException(file,error); }
        return id;
    }

    private static int shader(int type, String source) {
        int id = glCreateShader(type); glShaderSource(id,source); glCompileShader(id);
        int[] ok = new int[1]; glGetShaderiv(id,GL_COMPILE_STATUS,ok,0);
        if (ok[0] == 0) throw new IllegalStateException(glGetShaderInfoLog(id));
        return id;
    }

    private static int program(String vertex, String fragment) {
        int v = shader(GL_VERTEX_SHADER,vertex), f = shader(GL_FRAGMENT_SHADER,fragment);
        int id = glCreateProgram(); glAttachShader(id,v); glAttachShader(id,f); glLinkProgram(id);
        int[] ok = new int[1]; glGetProgramiv(id,GL_LINK_STATUS,ok,0);
        if (ok[0] == 0) throw new IllegalStateException(glGetProgramInfoLog(id));
        glDeleteShader(v); glDeleteShader(f); return id;
    }
}
