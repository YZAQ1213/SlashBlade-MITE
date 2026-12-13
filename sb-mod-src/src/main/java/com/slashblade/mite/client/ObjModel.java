package com.slashblade.mite.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL11;

/**
 * 极简 Wavefront OBJ 读取/渲染器，只支持拔刀剑模型用到的语法
 * （v / vt / f，可选 vn 被忽略；g 分组）。
 */
public final class ObjModel {
    private final float[] verts;
    private final float[] uvs;
    /** 每个分组的三角形顶点列表：{vIndex, tIndex} 展开成一维 int 数组。 */
    private final Map<String, int[]> groups = new HashMap<String, int[]>();

    private ObjModel(float[] verts, float[] uvs, Map<String, int[]> groups) {
        this.verts = verts;
        this.uvs = uvs;
        this.groups.putAll(groups);
    }

    public static ObjModel load(String path) {
        try {
            InputStream in = ObjModel.class.getResourceAsStream(path);
            if (in == null) {
                System.out.println("[slashblade] OBJ not found on classpath: " + path);
                return null;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            List<float[]> vs = new ArrayList<float[]>();
            List<float[]> ts = new ArrayList<float[]>();
            Map<String, List<int[]>> tmp = new HashMap<String, List<int[]>>();
            String cur = "default";
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] p = line.split("\\s+");
                if (p[0].equals("v")) {
                    vs.add(new float[] { f(p[1]), f(p[2]), f(p[3]) });
                } else if (p[0].equals("vt")) {
                    ts.add(new float[] { f(p[1]), f(p[2]) });
                } else if (p[0].equals("g") || p[0].equals("o")) {
                    cur = p.length > 1 ? p[1] : "default";
                } else if (p[0].equals("f")) {
                    List<int[]> faces = tmp.get(cur);
                    if (faces == null) {
                        faces = new ArrayList<int[]>();
                        tmp.put(cur, faces);
                    }
                    int[] tri = new int[(p.length - 1) * 2];
                    for (int i = 1; i < p.length; i++) {
                        String[] b = p[i].split("/");
                        int vi = Integer.parseInt(b[0]);
                        int ti = b.length > 1 && !b[1].isEmpty() ? Integer.parseInt(b[1]) : -1;
                        tri[(i - 1) * 2] = vi > 0 ? vi - 1 : vs.size() + vi;
                        tri[(i - 1) * 2 + 1] = ti > 0 ? ti - 1 : -1;
                    }
                    faces.add(tri);
                }
            }
            r.close();
            float[] va = new float[vs.size() * 3];
            for (int i = 0; i < vs.size(); i++) {
                va[i * 3] = vs.get(i)[0];
                va[i * 3 + 1] = vs.get(i)[1];
                va[i * 3 + 2] = vs.get(i)[2];
            }
            float[] ta = new float[ts.size() * 2];
            for (int i = 0; i < ts.size(); i++) {
                ta[i * 2] = ts.get(i)[0];
                ta[i * 2 + 1] = ts.get(i)[1];
            }
            Map<String, int[]> out = new HashMap<String, int[]>();
            for (Map.Entry<String, List<int[]>> e : tmp.entrySet()) {
                List<int[]> fl = e.getValue();
                List<Integer> flat = new ArrayList<Integer>();
                for (int[] f : fl) {
                    // 扇形三角化，保证任意多边形都能画
                    int n = f.length / 2;
                    for (int i = 1; i + 1 < n; i++) {
                        flat.add(f[0]);
                        flat.add(f[1]);
                        flat.add(f[i * 2]);
                        flat.add(f[i * 2 + 1]);
                        flat.add(f[(i + 1) * 2]);
                        flat.add(f[(i + 1) * 2 + 1]);
                    }
                }
                int[] arr = new int[flat.size()];
                for (int i = 0; i < arr.length; i++) {
                    arr[i] = flat.get(i);
                }
                out.put(e.getKey(), arr);
            }
            org.apache.logging.log4j.LogManager.getLogger("slashblade").info(
                    "[obj] " + path + " v=" + vs.size() + " vt=" + ts.size() + " groups=" + out.keySet());
            return new ObjModel(va, ta, out);
        } catch (Throwable t) {
            System.out.println("[slashblade] OBJ load failed: " + t);
            return null;
        }
    }

    private static float f(String s) {
        return Float.parseFloat(s);
    }

    public boolean has(String group) {
        return groups.containsKey(group);
    }

    /** 用当前纹理/矩阵绘制一个分组。 */
    public void renderPart(String group) {
        int[] tri = groups.get(group);
        if (tri == null) {
            return;
        }
        GL11.glBegin(GL11.GL_TRIANGLES);
        for (int i = 0; i + 5 < tri.length; i += 6) {
            for (int k = 0; k < 3; k++) {
                int vi = tri[i + k * 2];
                int ti = tri[i + k * 2 + 1];
                if (ti >= 0 && ti * 2 + 1 < uvs.length) {
                    // OBJ 的 v 轴朝上，Minecraft 贴图的 v 轴朝下，必须翻转
                    GL11.glTexCoord2f(uvs[ti * 2], 1.0F - uvs[ti * 2 + 1]);
                }
                GL11.glVertex3f(verts[vi * 3], verts[vi * 3 + 1], verts[vi * 3 + 2]);
            }
        }
        GL11.glEnd();
    }
}
