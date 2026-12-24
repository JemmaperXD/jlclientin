package jldlc.internal;

import java.lang.reflect.Method;
import net.minecraft.client.entity.ClientAvatarState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.Camera;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

public final class CameraProjection {
   private static Method getFovMethod;
   private static boolean fovMethodFailed;
   private final Matrix4f projectionMatrix;
   private final Matrix4f viewMatrix;
   private final Matrix4f viewProjectionMatrix;
   private final Vec3 ust;
   private final float usu;
   private final float usv;
   private static CameraProjection cachedInstance;
   private static long cachedFrame = -1L;
   private static float cachedFov = Float.NaN;
   private final Vector4f tmpVec = new Vector4f();

   private CameraProjection(Matrix4f matrix4f, Matrix4f matrix4f2, Vec3 arg, float f, float g) {
      this.projectionMatrix = matrix4f;
      this.viewMatrix = matrix4f2;
      this.viewProjectionMatrix = new Matrix4f(matrix4f).mul(matrix4f2);
      this.ust = arg;
      this.usu = f;
      this.usv = g;
   }

   public static CameraProjection capture(float f, float g, float h) {
      CameraProjection usn2 = cachedInstance;
      if (usn2 != null && cachedFrame == FrameClock.frame() && cachedFov == f && usn2.usu == g && usn2.usv == h) {
         return usn2;
      } else {
         usn2 = captureMatrices(f, g, h);
         cachedInstance = usn2;
         cachedFrame = FrameClock.frame();
         cachedFov = f;
         return usn2;
      }
   }

   public static CameraProjection fresh(float f, float g, float h) {
      return captureMatrices(f, g, h);
   }

   private static CameraProjection captureMatrices(float f, float g, float h) {
      Minecraft client = Minecraft.getInstance();
      GameRenderer gameRenderer = client.gameRenderer;
      Camera camera = gameRenderer.getMainCamera();
      Matrix4f matrix4f = new Matrix4f(gameRenderer.getProjectionMatrix(resolveFov(gameRenderer, camera, f)));
      if ((Boolean)client.options.bobView().get() && client.getCameraEntity() instanceof AbstractClientPlayer abstractClientPlayer) {
         matrix4f.mul(bobbingMatrix(abstractClientPlayer, camera.getPartialTickTime()));
      }

      Matrix4f matrix4f2 = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
      return new CameraProjection(matrix4f, matrix4f2, camera.position(), g, h);
   }

   private static float resolveFov(GameRenderer arg, Camera arg2, float f) {
      if (getFovMethod == null && !fovMethodFailed) {
         for (Method method : GameRenderer.class.getDeclaredMethods()) {
            Class[] class2 = method.getParameterTypes();
            if (method.getReturnType() == float.class && class2.length == 3 && class2[0] == Camera.class && class2[1] == float.class && class2[2] == boolean.class) {
               method.setAccessible(true);
               getFovMethod = method;
               break;
            }
         }

         fovMethodFailed = getFovMethod == null;
      }

      if (getFovMethod != null) {
         try {
            return (Float)getFovMethod.invoke(arg, arg2, f, true);
         } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
            fovMethodFailed = true;
            getFovMethod = null;
         }
      }

      return ((Integer)Minecraft.getInstance().options.fov().get()).floatValue();
   }

   private static Matrix4f bobbingMatrix(AbstractClientPlayer arg, float f) {
      ClientAvatarState PlayerLikeState = arg.avatarState();
      float f2 = PlayerLikeState.getBackwardsInterpolatedWalkDistance(f);
      float f3 = PlayerLikeState.getInterpolatedBob(f);
      PoseStack matrixStack = new PoseStack();
      matrixStack.translate(Mth.sin(f2 * (float) Math.PI) * f3 * 0.5F, -Math.abs(Mth.cos(f2 * (float) Math.PI) * f3), 0.0F);
      matrixStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(f2 * (float) Math.PI) * f3 * 3.0F));
      matrixStack.mulPose(Axis.XP.rotationDegrees(Math.abs(Mth.cos(f2 * (float) Math.PI - 0.2F) * f3) * 5.0F));
      return matrixStack.last().pose();
   }

   public Vector4f viewSpace(double d, double e, double f) {
      Vector4f vector4f = new Vector4f((float)(d - this.ust.x), (float)(e - this.ust.y), (float)(f - this.ust.z), 1.0F);
      return this.viewMatrix.transform(vector4f);
   }

   public float depth(double d, double e, double f) {
      float f2 = (float)(d - this.ust.x);
      float f3 = (float)(e - this.ust.y);
      float f4 = (float)(f - this.ust.z);
      return -(this.viewMatrix.m02() * f2 + this.viewMatrix.m12() * f3 + this.viewMatrix.m22() * f4 + this.viewMatrix.m32());
   }

   public boolean project(double d, double e, double f, float[] fs) {
      Vector4f vector4f = this.tmpVec.set((float)(d - this.ust.x), (float)(e - this.ust.y), (float)(f - this.ust.z), 1.0F);
      this.viewProjectionMatrix.transform(vector4f);
      if (vector4f.w <= 0.05F) {
         return false;
      } else {
         fs[0] = (vector4f.x / vector4f.w * 0.5F + 0.5F) * this.usu;
         fs[1] = (0.5F - vector4f.y / vector4f.w * 0.5F) * this.usv;
         return true;
      }
   }

   public boolean project3(double d, double e, double f, float[] fs) {
      Vector4f vector4f = this.tmpVec.set((float)(d - this.ust.x), (float)(e - this.ust.y), (float)(f - this.ust.z), 1.0F);
      this.viewProjectionMatrix.transform(vector4f);
      if (vector4f.w <= 0.05F) {
         return false;
      } else {
         fs[0] = (vector4f.x / vector4f.w * 0.5F + 0.5F) * this.usu;
         fs[1] = (0.5F - vector4f.y / vector4f.w * 0.5F) * this.usv;
         fs[2] = 1.0F / vector4f.w;
         return true;
      }
   }

   public void direction(double d, double e, double f, float[] fs) {
      Vector4f vector4f = this.tmpVec.set((float)(d - this.ust.x), (float)(e - this.ust.y), (float)(f - this.ust.z), 1.0F);
      this.viewProjectionMatrix.transform(vector4f);
      float f2 = vector4f.x * this.usu;
      float f3 = -vector4f.y * this.usv;
      float f4 = (float)Math.hypot(f2, f3);
      if (f4 < 1.0E-4F) {
         fs[0] = 0.0F;
         fs[1] = 1.0F;
      } else {
         fs[0] = f2 / f4;
         fs[1] = f3 / f4;
      }
   }

   public float unitsPerBlock(double d, double e, double f) {
      float f2 = this.depth(d, e, f);
      return f2 <= 0.05F ? 0.0F : 0.5F * this.usv * this.projectionMatrix.m11() / f2;
   }

   public float width() {
      return this.usu;
   }

   public float height() {
      return this.usv;
   }

   public boolean projectSegment(double d, double e, double f, double g, double h, double i, float j, float[] fs, float[] gs) {
      float f2 = this.depth(d, e, f);
      float f3 = this.depth(g, h, i);
      if (f2 <= j && f3 <= j) {
         return false;
      } else {
         if (f2 < j) {
            double d2 = (j - f2) / (f3 - f2);
            d += (g - d) * d2;
            e += (h - e) * d2;
            f += (i - f) * d2;
         } else if (f3 < j) {
            double d3 = (j - f3) / (f2 - f3);
            g += (d - g) * d3;
            h += (e - h) * d3;
            i += (f - i) * d3;
         }

         if (!this.project(d, e, f, gs)) {
            return false;
         } else {
            fs[0] = gs[0];
            fs[1] = gs[1];
            if (!this.project(g, h, i, gs)) {
               return false;
            } else {
               fs[2] = gs[0];
               fs[3] = gs[1];
               return true;
            }
         }
      }
   }

   public Vec3 camera() {
      return this.ust;
   }

   public double distance(double d, double e, double f) {
      return Math.sqrt(this.ust.distanceToSqr(d, e, f));
   }
}
