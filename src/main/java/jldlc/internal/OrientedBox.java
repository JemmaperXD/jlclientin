package jldlc.internal;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class OrientedBox {
   private final Matrix4f transform;
   private final Matrix3f normalMatrix;
   private final float halfX;
   private final float halfY;
   private final float halfZ;

   OrientedBox(Matrix4f matrix, Matrix3f normals, float hx, float hy, float hz) {
      this.transform = matrix;
      this.normalMatrix = normals;
      this.halfX = hx;
      this.halfY = hy;
      this.halfZ = hz;
   }

   public Matrix4f matrix() {
      return this.transform;
   }

   public Matrix3f normals() {
      return this.normalMatrix;
   }

   public float hx() {
      return this.halfX;
   }

   public float hy() {
      return this.halfY;
   }

   public float hz() {
      return this.halfZ;
   }
}
