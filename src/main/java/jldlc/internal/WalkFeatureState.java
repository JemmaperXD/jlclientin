package jldlc.internal;

public final class WalkFeatureState {
   public double x;
   public double y;
   public double z;
   public float yaw;
   public float pitch;
   public double vx;
   public double vy;
   public double vz;
   public boolean ground;
   public boolean water;
   public boolean climb;
   public boolean collide;
   public boolean sprinting;
   public double speed = 0.1;
   public double dyaw1;
   public double dyaw2;
   public double dpitch1;
   public double dpitch2;
   public int sinceJump = 20;
}
