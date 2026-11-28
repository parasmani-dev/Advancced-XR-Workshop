package dev.parasmani.planets;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.*;
import com.google.ar.core.*;
import com.google.ar.core.exceptions.CameraNotAvailableException;
import java.io.*;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import static android.opengl.GLES20.*;

final class PlanetRenderer implements GLSurfaceView.Renderer {
    private final PlanetActivity activity;
    private final String planet;
    private final PlanetMesh globe = PlanetMesh.create(false);
    private final PlanetMesh rings;
    private final FloatBuffer quad = PlanetMesh.floats(-1,-1, 1,-1, -1,1, 1,1);
    private final FloatBuffer cameraUv = PlanetMesh.floats(0,0, 0,0, 0,0, 0,0);
    private final float[] model = new float[16], view = new float[16], projection = new float[16],
        mv = new float[16], mvp = new float[16];
    volatile Session session;
    private Anchor anchor;
    private int width = 1, height = 1;
    private int cameraProgram, meshProgram, cameraTexture, surfaceTexture, ringsTexture;
    private String previous;
    private long firstFrame;

    PlanetRenderer(PlanetActivity activity, String planet) {
        this.activity = activity; this.planet = planet;
        rings = "Saturn".equals(planet) ? PlanetMesh.create(true) : null;
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        cameraProgram = program(
            "attribute vec2 pos,uv; varying vec2 coord; void main(){coord=uv;gl_Position=vec4(pos,0.,1.);}",
            "#extension GL_OES_EGL_image_external : require\nprecision mediump float; uniform samplerExternalOES image; varying vec2 coord;void main(){gl_FragColor=texture2D(image,coord);}");
        meshProgram = program(
            "attribute vec3 pos;attribute vec2 uv;uniform mat4 mvp,model;varying vec2 coord;varying vec3 norm;void main(){coord=uv;norm=mat3(model)*pos;gl_Position=mvp*vec4(pos,1.);}",
            "precision mediump float;uniform sampler2D image;uniform float ring;varying vec2 coord;varying vec3 norm;void main(){vec4 c=texture2D(image,coord);float lit=.36+.70*max(0.,dot(normalize(norm),normalize(vec3(-.55,.7,.6))));gl_FragColor=vec4(c.rgb*mix(lit,1.,ring),c.a);}");
        cameraTexture = texture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES);
        surfaceTexture = load(planet + ".jpg");
        if (rings != null) ringsTexture = load("Rings.png");
        glClearColor(0.03f, 0.06f, 0.1f, 1);
    }
    @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
        width = w; height = h; glViewport(0, 0, w, h);
    }
    @Override public void onDrawFrame(GL10 gl) {
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        Session current = session;
        if (current == null) return;
        try {
            current.setDisplayGeometry(activity.getWindowManager().getDefaultDisplay().getRotation(), width, height);
            current.setCameraTextureName(cameraTexture);
            Frame frame = current.update();
            if (frame.getTimestamp() == 0) return;
            background(frame);
            Camera camera = frame.getCamera();
            if (camera.getTrackingState() != TrackingState.TRACKING) {
                status("Move your phone slowly in a well-lit area."); return;
            }
            if (anchor == null) {
                float[] point = camera.getPose().transformPoint(new float[]{0, 0, -1.1f});
                anchor = current.createAnchor(Pose.makeTranslation(point));
                firstFrame = frame.getTimestamp();
            }
            if (anchor.getTrackingState() != TrackingState.TRACKING) {
                status("Move back toward the planet to recover tracking."); return;
            }
            status("");
            camera.getProjectionMatrix(projection, 0, 0.03f, 50f);
            camera.getViewMatrix(view, 0);
            anchor.getPose().toMatrix(model, 0);
            Matrix.rotateM(model, 0, rings == null ? 10 : 24, 1, 0, 0);
            Matrix.rotateM(model, 0, rings == null ? -8 : -17, 0, 0, 1);
            Matrix.rotateM(model, 0, (float)(((frame.getTimestamp()-firstFrame)*1e-9*12)%360), 0, 1, 0);
            float scale = rings == null ? 0.19f : 0.135f;
            Matrix.scaleM(model, 0, scale, scale, scale);
            Matrix.multiplyMM(mv, 0, view, 0, model, 0);
            Matrix.multiplyMM(mvp, 0, projection, 0, mv, 0);
            glEnable(GL_DEPTH_TEST);
            draw(globe, surfaceTexture, false);
            if (rings != null) {
                glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                glDepthMask(false); draw(rings, ringsTexture, true); glDepthMask(true); glDisable(GL_BLEND);
            }
        } catch (CameraNotAvailableException e) {
            status("Camera unavailable. Return to the gallery and try again.");
        }
    }

    private void status(String message) {
        if (!message.equals(previous)) { previous = message; activity.message(message); }
    }
    void releaseAnchor() { if (anchor != null) { anchor.detach(); anchor = null; } }

    private void background(Frame frame) {
        quad.position(0); cameraUv.position(0);
        frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, quad,
            Coordinates2d.TEXTURE_NORMALIZED, cameraUv);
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

    private void draw(PlanetMesh mesh, int map, boolean ring) {
        glUseProgram(meshProgram);
        glUniformMatrix4fv(glGetUniformLocation(meshProgram,"mvp"),1,false,mvp,0);
        glUniformMatrix4fv(glGetUniformLocation(meshProgram,"model"),1,false,model,0);
        glUniform1f(glGetUniformLocation(meshProgram,"ring"),ring ? 1 : 0);
        glBindTexture(GL_TEXTURE_2D,map);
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
        try (InputStream in = activity.getAssets().open("Maps/" + file)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPremultiplied = false;
            Bitmap bmp = BitmapFactory.decodeStream(in, null, options);
            GLUtils.texImage2D(GL_TEXTURE_2D,0,bmp,0); bmp.recycle();
        } catch (IOException e) { throw new IllegalStateException(file,e); }
        return id;
    }
    private static int shader(int type, String source) {
        int id = glCreateShader(type); glShaderSource(id,source); glCompileShader(id);
        int[] ok = new int[1]; glGetShaderiv(id,GL_COMPILE_STATUS,ok,0);
        if (ok[0] == 0) throw new IllegalStateException(glGetShaderInfoLog(id));
        return id;
    }
    private static int program(String vert, String frag) {
        int v = shader(GL_VERTEX_SHADER,vert), f = shader(GL_FRAGMENT_SHADER,frag);
        int id = glCreateProgram(); glAttachShader(id,v); glAttachShader(id,f); glLinkProgram(id);
        int[] ok = new int[1]; glGetProgramiv(id,GL_LINK_STATUS,ok,0);
        if (ok[0] == 0) throw new IllegalStateException(glGetProgramInfoLog(id));
        glDeleteShader(v); glDeleteShader(f); return id;
    }
}
