package jldlc.internal;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.joml.Vector3f;

public final class ShardMesh {
   private static final float spp = 0.0625F;
   int shards;
   int vertices;
   int[] start = new int[256];
   int[] count = new int[256];
   float[] center = new float[768];
   float[] pos = new float[24576];
   float[] nrm = new float[24576];
   int[] code = new int[8192];
   private final Random random;
   private final float[] halfExtents = new float[3];
   private final Vector3f tmpVec = new Vector3f();
   private OrientedBox currentBox;
   private int shardStartVertex;

   private ShardMesh(Random random) {
      this.random = random;
   }

   static ShardMesh build(List<OrientedBox> list, boolean bl, Random random) {
      ShardMesh spo2 = new ShardMesh(random);
      if (bl) {
         double d = 0.0;

         for (OrientedBox spg2 : list) {
            d += 8.0 * spg2.hx() * spg2.hy() * spg2.hz();
         }

         float f = clamp((float)Math.cbrt(d / 260.0), 0.1125F, 0.375F);

         for (OrientedBox spg3 : list) {
            spo2.buildVoxelBox(spg3, f);
         }
      } else {
         double d2 = 0.0;

         for (OrientedBox spg4 : list) {
            d2 += 8.0 * (spg4.hx() * spg4.hy() + spg4.hy() * spg4.hz() + spg4.hx() * spg4.hz());
         }

         float f2 = clamp((float)Math.sqrt(2.0 * d2 / 620.0), 0.1375F, 0.375F);

         for (OrientedBox spg5 : list) {
            spo2.buildShatteredBox(spg5, f2, 0.046875F);
         }
      }

      return spo2;
   }

   private void setBox(OrientedBox arg) {
      this.currentBox = arg;
      this.halfExtents[0] = arg.hx();
      this.halfExtents[1] = arg.hy();
      this.halfExtents[2] = arg.hz();
   }

   private void buildShatteredBox(OrientedBox arg, float f, float g) {
      this.setBox(arg);

      for (int i = 0; i < 3; i++) {
         for (byte b = 1; b >= -1; b -= 2) {
            int i2 = (i + 1) % 3;
            int i3 = (i + 2) % 3;
            int i4 = Math.max(1, Math.round(2.0F * this.halfExtents[i2] / f));
            int i5 = Math.max(1, Math.round(2.0F * this.halfExtents[i3] / f));
            float[][][] fs = new float[i4 + 1][i5 + 1][];

            for (int i6 = 0; i6 <= i4; i6++) {
               for (int i7 = 0; i7 <= i5; i7++) {
                  float f2 = -this.halfExtents[i2] + 2.0F * this.halfExtents[i2] * i6 / i4;
                  float f3 = -this.halfExtents[i3] + 2.0F * this.halfExtents[i3] * i7 / i5;
                  if (i6 > 0 && i6 < i4) {
                     f2 += (this.random.nextFloat() - 0.5F) * 1.5F * this.halfExtents[i2] / i4;
                  }

                  if (i7 > 0 && i7 < i5) {
                     f3 += (this.random.nextFloat() - 0.5F) * 1.5F * this.halfExtents[i3] / i5;
                  }

                  float[] fs2 = new float[3];
                  fs2[i] = b * this.halfExtents[i];
                  fs2[i2] = f2;
                  fs2[i3] = f3;
                  fs[i6][i7] = fs2;
               }
            }

            float[] fs5 = new float[3];
            fs5[i] = b;

            for (int i8 = 0; i8 < i4; i8++) {
               for (int i9 = 0; i9 < i5; i9++) {
                  float[] fs6 = fs[i8][i9];
                  float[] fs7 = fs[i8 + 1][i9];
                  float[] fs3 = fs[i8 + 1][i9 + 1];
                  float[] fs4 = fs[i8][i9 + 1];
                  if (this.random.nextBoolean()) {
                     this.emitShard(fs6, fs7, fs3, fs5, g);
                     this.emitShard(fs6, fs3, fs4, fs5, g);
                  } else {
                     this.emitShard(fs6, fs7, fs4, fs5, g);
                     this.emitShard(fs7, fs3, fs4, fs5, g);
                  }
               }
            }
         }
      }
   }

   private void emitShard(float[] fs, float[] gs, float[] hs, float[] is, float f) {
      float[] fs2 = insetPoint(fs, is, f);
      float[] fs3 = insetPoint(gs, is, f);
      float[] fs4 = insetPoint(hs, is, f);
      float f2 = (fs[0] + gs[0] + hs[0]) / 3.0F;
      float f3 = (fs[1] + gs[1] + hs[1]) / 3.0F;
      float f4 = (fs[2] + gs[2] + hs[2]) / 3.0F;
      this.beginShard();
      this.emitTriangle(fs, gs, hs, is[0], is[1], is[2], this.edgeOnOuterFace(gs, hs), this.edgeOnOuterFace(hs, fs), this.edgeOnOuterFace(fs, gs), 0);
      this.emitTriangle(fs2, fs4, fs3, -is[0], -is[1], -is[2], 2, 2, 2, 1);
      this.emitShardSide(fs, gs, fs2, fs3, is, f2, f3, f4);
      this.emitShardSide(gs, hs, fs3, fs4, is, f2, f3, f4);
      this.emitShardSide(hs, fs, fs4, fs2, is, f2, f3, f4);
      this.finishShard();
   }

   private void emitShardSide(float[] fs, float[] gs, float[] hs, float[] is, float[] js, float f, float g, float h) {
      float f2 = gs[0] - fs[0];
      float f3 = gs[1] - fs[1];
      float f4 = gs[2] - fs[2];
      float f5 = f3 * js[2] - f4 * js[1];
      float f6 = f4 * js[0] - f2 * js[2];
      float f7 = f2 * js[1] - f3 * js[0];
      if (f5 * (fs[0] - f) + f6 * (fs[1] - g) + f7 * (fs[2] - h) < 0.0F) {
         f5 = -f5;
         f6 = -f6;
         f7 = -f7;
      }

      float f8 = (float)Math.sqrt(f5 * f5 + f6 * f6 + f7 * f7);
      if (!(f8 < 1.0E-7F)) {
         f5 /= f8;
         f6 /= f8;
         f7 /= f8;
         this.emitTriangle(fs, gs, is, f5, f6, f7, 0, 2, 0, 1);
         this.emitTriangle(fs, is, hs, f5, f6, f7, 0, 0, 2, 1);
      }
   }

   private void buildVoxelBox(OrientedBox arg, float f) {
      this.setBox(arg);
      int[] is = new int[3];

      for (int i = 0; i < 3; i++) {
         is[i] = Math.max(1, Math.round(2.0F * this.halfExtents[i] / f));
      }

      int[] is2 = new int[3];
      float[] fs = new float[3];
      float[] fs2 = new float[3];

      for (int i2 = 0; i2 < is[0]; i2++) {
         for (int i3 = 0; i3 < is[1]; i3++) {
            for (int i4 = 0; i4 < is[2]; i4++) {
               is2[0] = i2;
               is2[1] = i3;
               is2[2] = i4;

               for (int i5 = 0; i5 < 3; i5++) {
                  fs[i5] = -this.halfExtents[i5] + 2.0F * this.halfExtents[i5] * is2[i5] / is[i5];
                  fs2[i5] = -this.halfExtents[i5] + 2.0F * this.halfExtents[i5] * (is2[i5] + 1) / is[i5];
               }

               this.beginShard();

               for (int i9 = 0; i9 < 3; i9++) {
                  for (byte b = 1; b >= -1; b -= 2) {
                     int i6 = (i9 + 1) % 3;
                     int i7 = (i9 + 2) % 3;
                     boolean flag = b > 0 ? is2[i9] == is[i9] - 1 : is2[i9] == 0;
                     float[] fs3 = corner(i9, b, i6, i7, fs, fs2, false, false);
                     float[] fs4 = corner(i9, b, i6, i7, fs, fs2, true, false);
                     float[] fs5 = corner(i9, b, i6, i7, fs, fs2, true, true);
                     float[] fs6 = corner(i9, b, i6, i7, fs, fs2, false, true);
                     float f2 = i9 == 0 ? b : 0.0F;
                     float f3 = i9 == 1 ? b : 0.0F;
                     float f4 = i9 == 2 ? b : 0.0F;
                     int i8 = flag ? 0 : 1;
                     this.emitTriangle(fs3, fs4, fs5, f2, f3, f4, this.outerFaceCode(flag, fs4, fs5), 2, this.outerFaceCode(flag, fs3, fs4), i8);
                     this.emitTriangle(fs3, fs5, fs6, f2, f3, f4, this.outerFaceCode(flag, fs5, fs6), this.outerFaceCode(flag, fs6, fs3), 2, i8);
                  }
               }

               this.finishShard();
            }
         }
      }
   }

   private static float[] corner(int i, int j, int k, int l, float[] fs, float[] gs, boolean bl, boolean bl2) {
      float[] fs2 = new float[3];
      fs2[i] = j > 0 ? gs[i] : fs[i];
      fs2[k] = bl ? gs[k] : fs[k];
      fs2[l] = bl2 ? gs[l] : fs[l];
      return fs2;
   }

   private int outerFaceCode(boolean bl, float[] fs, float[] gs) {
      return bl ? this.edgeOnOuterFace(fs, gs) : 0;
   }

   private int edgeOnOuterFace(float[] fs, float[] gs) {
      int i = 0;

      for (int i2 = 0; i2 < 3; i2++) {
         if (Math.abs(Math.abs(fs[i2]) - this.halfExtents[i2]) < 1.0E-5F
            && Math.abs(Math.abs(gs[i2]) - this.halfExtents[i2]) < 1.0E-5F
            && fs[i2] > 0.0F == gs[i2] > 0.0F) {
            i++;
         }
      }

      return i >= 2 ? 1 : 0;
   }

   private static float[] insetPoint(float[] fs, float[] gs, float f) {
      return new float[]{fs[0] - gs[0] * f, fs[1] - gs[1] * f, fs[2] - gs[2] * f};
   }

   private void beginShard() {
      if (this.shards + 1 > this.start.length) {
         int i = this.start.length * 2;
         this.start = Arrays.copyOf(this.start, i);
         this.count = Arrays.copyOf(this.count, i);
         this.center = Arrays.copyOf(this.center, i * 3);
      }

      this.shardStartVertex = this.vertices;
   }

   private void finishShard() {
      int i = this.vertices - this.shardStartVertex;
      if (i > 0) {
         float f = 0.0F;
         float f2 = 0.0F;
         float f3 = 0.0F;

         for (int i2 = this.shardStartVertex; i2 < this.vertices; i2++) {
            f += this.pos[i2 * 3];
            f2 += this.pos[i2 * 3 + 1];
            f3 += this.pos[i2 * 3 + 2];
         }

         f /= i;
         f2 /= i;
         f3 /= i;

         for (int i3 = this.shardStartVertex; i3 < this.vertices; i3++) {
            this.pos[i3 * 3] = this.pos[i3 * 3] - f;
            this.pos[i3 * 3 + 1] = this.pos[i3 * 3 + 1] - f2;
            this.pos[i3 * 3 + 2] = this.pos[i3 * 3 + 2] - f3;
         }

         this.start[this.shards] = this.shardStartVertex;
         this.count[this.shards] = i;
         this.center[this.shards * 3] = f;
         this.center[this.shards * 3 + 1] = f2;
         this.center[this.shards * 3 + 2] = f3;
         this.shards++;
      }
   }

   private void emitTriangle(float[] fs, float[] gs, float[] hs, float f, float g, float h, int i, int j, int k, int l) {
      if (this.vertices + 3 > this.code.length) {
         int i2 = this.code.length * 2;
         this.code = Arrays.copyOf(this.code, i2);
         this.pos = Arrays.copyOf(this.pos, i2 * 3);
         this.nrm = Arrays.copyOf(this.nrm, i2 * 3);
      }

      this.tmpVec.set(f, g, h);
      this.currentBox.normals().transform(this.tmpVec);
      this.tmpVec.normalize();
      float f4 = this.tmpVec.x;
      float f2 = this.tmpVec.y;
      float f3 = this.tmpVec.z;
      int i3 = i + j * 3 + k * 9 + l * 27 << 24;
      this.emitVertex(fs, f4, f2, f3, 0xFF | i3);
      this.emitVertex(gs, f4, f2, f3, 0xFF00 | i3);
      this.emitVertex(hs, f4, f2, f3, 0xFF0000 | i3);
   }

   private void emitVertex(float[] fs, float f, float g, float h, int i) {
      this.tmpVec.set(fs[0], fs[1], fs[2]);
      this.currentBox.matrix().transformPosition(this.tmpVec);
      int i2 = this.vertices * 3;
      this.pos[i2] = this.tmpVec.x;
      this.pos[i2 + 1] = this.tmpVec.y;
      this.pos[i2 + 2] = this.tmpVec.z;
      this.nrm[i2] = f;
      this.nrm[i2 + 1] = g;
      this.nrm[i2 + 2] = h;
      this.code[this.vertices] = i;
      this.vertices++;
   }

   private static float clamp(float f, float g, float h) {
      return Math.max(g, Math.min(h, f));
   }
}
