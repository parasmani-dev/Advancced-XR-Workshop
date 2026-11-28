package dev.parasmani.planets;

import java.nio.*;

final class PlanetMesh {
    final FloatBuffer vertices;
    final ShortBuffer indices;
    final int count;

    private PlanetMesh(float[] data, short[] faces) {
        vertices = floats(data);
        indices = ByteBuffer.allocateDirect(faces.length * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
        indices.put(faces).position(0);
        count = faces.length;
    }

    static FloatBuffer floats(float... values) {
        FloatBuffer out = ByteBuffer.allocateDirect(values.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        out.put(values).position(0);
        return out;
    }

    // XYZ and UV are interleaved. Both meshes use an extra column at the seam.
    static PlanetMesh create(boolean rings) {
        int rows = rings ? 1 : 40, columns = 96;
        float[] data = new float[(rows + 1) * (columns + 1) * 5];
        short[] faces = new short[rows * columns * 6];
        int v = 0, f = 0;
        for (int row = 0; row <= rows; row++) {
            float y = (float)row / rows;
            double latitude = Math.PI * (0.5 - y);
            for (int col = 0; col <= columns; col++) {
                float x = (float)col / columns;
                double longitude = 2 * Math.PI * (x - 0.5);
                double radius = rings ? 1.24 + 1.1 * y : Math.cos(latitude);
                data[v++] = (float)(radius * Math.sin(longitude));
                data[v++] = rings ? 0 : (float)Math.sin(latitude);
                data[v++] = (float)(radius * Math.cos(longitude));
                data[v++] = rings ? y : x;
                data[v++] = rings ? 0.5f : y;
                if (row == rows || col == columns) continue;
                short a = (short)(row * (columns + 1) + col), b = (short)(a + columns + 1);
                faces[f++] = a; faces[f++] = b; faces[f++] = (short)(a + 1);
                faces[f++] = (short)(a + 1); faces[f++] = b; faces[f++] = (short)(b + 1);
            }
        }
        return new PlanetMesh(data, faces);
    }
}
