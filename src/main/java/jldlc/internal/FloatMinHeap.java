package jldlc.internal;

import java.util.Arrays;

public final class FloatMinHeap {
   private float[] keys = new float[1024];
   private int[] values = new int[1024];
   private int size;

   public FloatMinHeap() {
   }

   void clear() {
      this.size = 0;
   }

   boolean isEmpty() {
      return this.size == 0;
   }

   float topKey() {
      return this.keys[0];
   }

   void push(float f, int i) {
      if (this.size == this.keys.length) {
         this.keys = Arrays.copyOf(this.keys, this.size * 2);
         this.values = Arrays.copyOf(this.values, this.size * 2);
      }

      int i2 = this.size++;

      while (i2 > 0) {
         int i3 = i2 - 1 >> 1;
         if (this.keys[i3] <= f) {
            break;
         }

         this.keys[i2] = this.keys[i3];
         this.values[i2] = this.values[i3];
         i2 = i3;
      }

      this.keys[i2] = f;
      this.values[i2] = i;
   }

   int pop() {
      int i = this.values[0];
      this.size--;
      if (this.size > 0) {
         float f = this.keys[this.size];
         int i2 = this.values[this.size];
         int i3 = 0;

         while (true) {
            int i4 = i3 * 2 + 1;
            if (i4 >= this.size) {
               break;
            }

            int i5 = i4 + 1;
            int i6 = i5 < this.size && this.keys[i5] < this.keys[i4] ? i5 : i4;
            if (this.keys[i6] >= f) {
               break;
            }

            this.keys[i3] = this.keys[i6];
            this.values[i3] = this.values[i6];
            i3 = i6;
         }

         this.keys[i3] = f;
         this.values[i3] = i2;
      }

      return i;
   }
}
