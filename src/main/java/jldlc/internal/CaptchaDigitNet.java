package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CaptchaDigitNet {
   final int inputH;
   final int inputW;
   final int classes;
   private final List<Object> layers = new ArrayList<>();
   private final List<RecurrentLayerWeights> lstmLayers = new ArrayList<>();
   private float[] headWeights;
   private float[] headBias;
   private int headInput;
   private static final Object RELU = new Object();

   private CaptchaDigitNet(int i, int j, int k) {
      this.inputH = i;
      this.inputW = j;
      this.classes = k;
   }

   float[][] logits(float[] fs) throws InterruptedException {
      float[] fs2 = fs;
      int i = 3;
      int i2 = this.inputH;
      int i3 = this.inputW;

      for (Object obj : this.layers) {
         if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
         }

         if (obj == RELU) {
            for (int i11 = 0; i11 < fs2.length; i11++) {
               if (fs2[i11] < 0.0F) {
                  fs2[i11] = 0.0F;
               }
            }
         } else if (obj instanceof OnnxConvLayer eof2) {
            fs2 = conv2d(fs2, i2, i3, eof2);
            i = eof2.outChannels;
            i2 = eof2.outH;
            i3 = eof2.outW;
         } else if (obj instanceof PoolLayer eps2) {
            int i4 = (i2 - eps2.kernelH) / eps2.strideH + 1;
            int i5 = (i3 - eps2.kernelW) / eps2.strideW + 1;
            fs2 = maxPool2d(fs2, i, i2, i3, eps2, i4, i5);
            i2 = i4;
            i3 = i5;
         }
      }

      float[][] fs3 = new float[i3][i];

      for (int i8 = 0; i8 < i; i8++) {
         for (int i9 = 0; i9 < i3; i9++) {
            fs3[i9][i8] = fs2[i8 * i3 + i9];
         }
      }

      for (RecurrentLayerWeights eoz2 : this.lstmLayers) {
         fs3 = runLstm(fs3, eoz2);
      }

      float[][] fs4 = new float[fs3.length][this.classes];

      for (int i10 = 0; i10 < fs3.length; i10++) {
         float[] fs5 = fs3[i10];
         float[] fs6 = fs4[i10];

         for (int i12 = 0; i12 < this.classes; i12++) {
            fs6[i12] = this.headBias[i12];
         }

         for (int i13 = 0; i13 < this.headInput; i13++) {
            float f = fs5[i13];
            int i6 = i13 * this.classes;

            for (int i7 = 0; i7 < this.classes; i7++) {
               fs6[i7] += f * this.headWeights[i6 + i7];
            }
         }
      }

      return fs4;
   }

   private static float[] conv2d(float[] fs, int i, int j, OnnxConvLayer arg) {
      int i2 = arg.outH;
      int i3 = arg.outW;
      int i4 = arg.kernelW;
      int i5 = (i2 - 1) * arg.strideH + arg.kernelH;
      float[] fs2 = new float[i3];
      float[][] fs3 = new float[arg.inChannels * i5 * i4][];

      for (int i6 = 0; i6 < arg.inChannels; i6++) {
         for (int i7 = 0; i7 < i5; i7++) {
            int i8 = i7 - arg.padTop;

            for (int i9 = 0; i9 < i4; i9++) {
               float[] fs4 = fs2;
               if (i8 >= 0 && i8 < i) {
                  fs4 = new float[i3];
                  int i10 = i6 * i * j + i8 * j;
                  int i11 = i9 - arg.padLeft;
                  if (arg.strideW == 1) {
                     int i21 = Math.max(0, -i11);
                     int i23 = Math.min(i3, j - i11);
                     if (i21 < i23) {
                        System.arraycopy(fs, i10 + i21 + i11, fs4, i21, i23 - i21);
                     }
                  } else {
                     for (int i12 = 0; i12 < i3; i12++) {
                        int i13 = i12 * arg.strideW + i11;
                        if (i13 >= 0 && i13 < j) {
                           fs4[i12] = fs[i10 + i13];
                        }
                     }
                  }
               }

               fs3[(i6 * i5 + i7) * i4 + i9] = fs4;
            }
         }
      }

      int i17 = arg.kernelH * i4;
      float[] fs5 = new float[arg.outChannels * i2 * i3];
      float[] fs6 = new float[i3];

      for (int i18 = 0; i18 < arg.outChannels; i18++) {
         float f = arg.biases[i18];

         for (int i19 = 0; i19 < i2; i19++) {
            Arrays.fill(fs6, f);

            for (int i20 = 0; i20 < arg.inChannels; i20++) {
               int i22 = (i18 * arg.inChannels + i20) * i17;

               for (int i24 = 0; i24 < arg.kernelH; i24++) {
                  int i14 = (i20 * i5 + i19 * arg.strideH + i24) * i4;
                  int i15 = i22 + i24 * i4;
                  if (i4 == 3) {
                     accumulate3(fs6, fs3[i14], fs3[i14 + 1], fs3[i14 + 2], arg.weights[i15], arg.weights[i15 + 1], arg.weights[i15 + 2], i3);
                  } else {
                     for (int i16 = 0; i16 < i4; i16++) {
                        accumulate(fs6, fs3[i14 + i16], arg.weights[i15 + i16], i3);
                     }
                  }
               }
            }

            System.arraycopy(fs6, 0, fs5, (i18 * i2 + i19) * i3, i3);
         }
      }

      return fs5;
   }

   private static void accumulate3(float[] fs, float[] gs, float[] hs, float[] is, float f, float g, float h, int i) {
      for (int i2 = 0; i2 < i; i2++) {
         fs[i2] += f * gs[i2] + g * hs[i2] + h * is[i2];
      }
   }

   private static void accumulate(float[] fs, float[] gs, float f, int i) {
      for (int i2 = 0; i2 < i; i2++) {
         fs[i2] += f * gs[i2];
      }
   }

   private static float[] maxPool2d(float[] fs, int i, int j, int k, PoolLayer arg, int l, int m) {
      float[] fs2 = new float[i * l * m];

      for (int i2 = 0; i2 < i; i2++) {
         int i3 = i2 * j * k;
         int i4 = i2 * l * m;

         for (int i5 = 0; i5 < l; i5++) {
            for (int i6 = 0; i6 < m; i6++) {
               float f = Float.NEGATIVE_INFINITY;

               for (int i7 = 0; i7 < arg.kernelH; i7++) {
                  int i8 = i3 + (i5 * arg.strideH + i7) * k + i6 * arg.strideW;

                  for (int i9 = 0; i9 < arg.kernelW; i9++) {
                     float f2 = fs[i8 + i9];
                     if (f2 > f) {
                        f = f2;
                     }
                  }
               }

               fs2[i4 + i5 * m + i6] = f;
            }
         }
      }

      return fs2;
   }

   private static float[][] runLstm(float[][] fs, RecurrentLayerWeights arg) {
      int i = fs.length;
      int i2 = arg.epd;
      int i3 = 4 * i2;
      float[][] fs2 = new float[i][arg.epf * i2];
      float[] fs3 = new float[i3];
      float[] fs4 = new float[i3];

      for (int i4 = 0; i4 < arg.epf; i4++) {
         boolean flag = arg.epg || i4 == 1;
         int i5 = i4 * 2 * i3;

         for (int i6 = 0; i6 < i3; i6++) {
            fs4[i6] = arg.epc[i5 + i6] + arg.epc[i5 + i3 + i6];
         }

         float[] fs7 = new float[i2];
         float[] fs5 = new float[i2];

         for (int i7 = 0; i7 < i; i7++) {
            int i8 = flag ? i - 1 - i7 : i7;
            float[] fs6 = fs[i8];
            System.arraycopy(fs4, 0, fs3, 0, i3);

            for (int i9 = 0; i9 < arg.epe; i9++) {
               accumulate(fs3, arg.epa[i4 * arg.epe + i9], fs6[i9], i3);
            }

            for (int i11 = 0; i11 < i2; i11++) {
               accumulate(fs3, arg.epb[i4 * i2 + i11], fs7[i11], i3);
            }

            float[] fs8 = fs2[i8];

            for (int i10 = 0; i10 < i2; i10++) {
               float f = sigmoid(fs3[i10]);
               float f2 = sigmoid(fs3[i2 + i10]);
               float f3 = sigmoid(fs3[2 * i2 + i10]);
               float f4 = (float)Math.tanh(fs3[3 * i2 + i10]);
               fs5[i10] = f3 * fs5[i10] + f * f4;
               fs7[i10] = f2 * (float)Math.tanh(fs5[i10]);
               fs8[i4 * i2 + i10] = fs7[i10];
            }
         }
      }

      return fs2;
   }

   private static float sigmoid(float f) {
      return (float)(1.0 / (1.0 + Math.exp(-f)));
   }

   static CaptchaDigitNet parse(byte[] bs) {
      ProtoReader epm2 = new ProtoReader(bs, 0, bs.length);
      ProtoReader epm3 = null;

      while (epm2.more()) {
         int i = epm2.tag();
         if (i >>> 3 == 7 && (i & 7) == 2) {
            epm3 = epm2.sub();
         } else {
            epm2.skip(i & 7);
         }
      }

      if (epm3 == null) {
         throw new IllegalArgumentException("no graph");
      } else {
         ArrayList list2 = new ArrayList();
         HashMap map = new HashMap();
         ArrayList list = new ArrayList();

         while (epm3.more()) {
            int i2 = epm3.tag();
            int i3 = i2 >>> 3;
            if (i3 == 1 && (i2 & 7) == 2) {
               list2.add(ModelNode.read(epm3.sub()));
            } else if (i3 == 5 && (i2 & 7) == 2) {
               OnnxTensor epz2 = OnnxTensor.read(epm3.sub());
               map.put(epz2.name, epz2);
            } else if (i3 == 11 && (i2 & 7) == 2) {
               list.add(epm3.sub());
            } else {
               epm3.skip(i2 & 7);
            }
         }

         long[] ls = null;

         for (ProtoReader epm4 : (Iterable<ProtoReader>)(list)) {
            TensorShapeInfo eou2 = TensorShapeInfo.read(epm4);
            if (!map.containsKey(eou2.tensorName)) {
               ls = eou2.tensorDims;
               break;
            }
         }

         if (ls != null && ls.length == 4 && ls[1] == 3L && ls[2] > 0L && ls[3] > 0L) {
            return buildGraph(list2, map, (int)ls[2], (int)ls[3]);
         } else {
            throw new IllegalArgumentException("input shape");
         }
      }
   }

   private static CaptchaDigitNet buildGraph(List<ModelNode> list, Map<String, OnnxTensor> map, int i, int j) {
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();
      float[] fs = null;
      float[] fs2 = null;
      int i2 = 0;
      int i3 = 3;
      int i4 = i;
      int i5 = j;
      int i6 = -1;

      for (ModelNode epj2 : list) {
         String text = epj2.op;
         switch (text) {
            case "Conv":
               if (i6 < 0 && fs == null) {
                  OnnxTensor epz6 = requireInitializer(map, epj2, 1);
                  if (epz6.dims.length == 4 && epz6.dims[1] == i3) {
                     int i11 = (int)epz6.dims[0];
                     int i13 = (int)epz6.dims[2];
                     int i14 = (int)epz6.dims[3];
                     float[] fs8 = epj2.inputs.size() > 2 && !epj2.inputs.get(2).isEmpty() ? requireInitializer(map, epj2, 2).data : new float[i11];
                     long[] ls4 = epj2.ints("pads", new long[]{0L, 0L, 0L, 0L});
                     long[] ls5 = epj2.ints("strides", new long[]{1L, 1L});
                     long[] ls6 = epj2.ints("dilations", new long[]{1L, 1L});
                     if (fs8.length == i11
                        && ls4.length == 4
                        && ls5.length == 2
                        && ls6[0] == 1L
                        && ls6[1] == 1L
                        && epj2.integer("group", 1L) == 1L
                        && epj2.string("auto_pad", "NOTSET").equals("NOTSET")) {
                        int i15 = (int)((i4 + ls4[0] + ls4[2] - i13) / ls5[0] + 1L);
                        int i16 = (int)((i5 + ls4[1] + ls4[3] - i14) / ls5[1] + 1L);
                        if (i15 > 0 && i16 > 0) {
                           list2.add(
                              new OnnxConvLayer(
                                 epz6.data,
                                 (float[])fs8.clone(),
                                 i11,
                                 i3,
                                 i13,
                                 i14,
                                 (int)ls4[0],
                                 (int)ls4[1],
                                 (int)ls5[0],
                                 (int)ls5[1],
                                 i15,
                                 i16
                              )
                           );
                           i3 = i11;
                           i4 = i15;
                           i5 = i16;
                           break;
                        }

                        throw new IllegalArgumentException("conv shape");
                     }

                     throw new IllegalArgumentException("conv attributes");
                  }

                  throw new IllegalArgumentException("conv weight");
               }

               throw new IllegalArgumentException("conv after cnn");
            case "BatchNormalization":
               if (!list2.isEmpty() && list2.get(list2.size() - 1) instanceof OnnxConvLayer eof2) {
                  float[] fs4 = requireInitializer(map, epj2, 1).data;
                  float[] fs5 = requireInitializer(map, epj2, 2).data;
                  float[] fs6 = requireInitializer(map, epj2, 3).data;
                  float[] fs7 = requireInitializer(map, epj2, 4).data;
                  float f2 = epj2.floating("epsilon", 1.0E-5F);
                  int i7 = eof2.inChannels * eof2.kernelH * eof2.kernelW;

                  for (int i8 = 0; i8 < eof2.outChannels; i8++) {
                     float f = (float)(fs4[i8] / Math.sqrt(fs7[i8] + f2));

                     for (int i9 = 0; i9 < i7; i9++) {
                        eof2.weights[i8 * i7 + i9] = eof2.weights[i8 * i7 + i9] * f;
                     }

                     eof2.biases[i8] = (eof2.biases[i8] - fs6[i8]) * f + fs5[i8];
                  }
                  break;
               }

               throw new IllegalArgumentException("bn without conv");
            case "Relu":
               if (i6 >= 0) {
                  throw new IllegalArgumentException("relu after cnn");
               }

               list2.add(RELU);
               break;
            case "MaxPool":
               long[] ls = epj2.ints("kernel_shape", null);
               long[] ls2 = epj2.ints("strides", ls);
               long[] ls3 = epj2.ints("pads", new long[]{0L, 0L, 0L, 0L});
               if (ls != null
                  && ls.length == 2
                  && ls2.length == 2
                  && ls3[0] == 0L
                  && ls3[1] == 0L
                  && ls3[2] == 0L
                  && ls3[3] == 0L
                  && epj2.integer("ceil_mode", 0L) == 0L
                  && i6 < 0) {
                  PoolLayer eps2 = new PoolLayer((int)ls[0], (int)ls[1], (int)ls2[0], (int)ls2[1]);
                  i4 = (i4 - eps2.kernelH) / eps2.strideH + 1;
                  i5 = (i5 - eps2.kernelW) / eps2.strideW + 1;
                  list2.add(eps2);
                  break;
               }

               throw new IllegalArgumentException("pool attributes");
            case "LSTM":
               if (i6 < 0) {
                  i6 = flattenedSize(i3, i4);
               }

               if (epj2.inputs.size() > 4 && !epj2.inputs.get(4).isEmpty()) {
                  throw new IllegalArgumentException("sequence_lens");
               }

               if (!epj2.has("activations")
                  && !epj2.has("clip")
                  && epj2.integer("input_forget", 0L) == 0L) {
                  String text3 = epj2.string("direction", "forward");
                  int i10 = text3.equals("bidirectional") ? 2 : 1;
                  int i12 = (int)epj2.integer("hidden_size", -1L);
                  OnnxTensor epz3 = requireInitializer(map, epj2, 1);
                  OnnxTensor epz4 = requireInitializer(map, epj2, 2);
                  float[] fs3 = epj2.inputs.size() > 3 && !epj2.inputs.get(3).isEmpty() ? requireInitializer(map, epj2, 3).data : new float[i10 * 8 * i12];
                  if (i12 > 0
                     && epz3.data.length == i10 * 4 * i12 * i6
                     && epz4.data.length == i10 * 4 * i12 * i12
                     && fs3.length == i10 * 8 * i12) {
                     list3.add(
                        new RecurrentLayerWeights(
                           packLstmWeights(epz3.data, i10, i12, i6),
                           packLstmWeights(epz4.data, i10, i12, i12),
                           fs3,
                           i12,
                           i6,
                           i10,
                           text3.equals("reverse")
                        )
                     );
                     i6 = i10 * i12;
                     break;
                  }

                  throw new IllegalArgumentException("lstm shape");
               }

               throw new IllegalArgumentException("lstm attributes");
            case "MatMul":
            case "Gemm":
               if (fs != null) {
                  throw new IllegalArgumentException("second head");
               }

               if (i6 < 0) {
                  i6 = flattenedSize(i3, i4);
               }

               OnnxTensor epz5 = requireInitializer(map, epj2, 1);
               boolean flag = epj2.op.equals("Gemm") && epj2.integer("transB", 0L) != 0L;
               if (!epj2.op.equals("Gemm")
                  || epj2.integer("transA", 0L) == 0L
                     && epj2.floating("alpha", 1.0F) == 1.0F
                     && epj2.floating("beta", 1.0F) == 1.0F) {
                  if (epz5.dims.length == 2 && epz5.dims[flag ? 1 : 0] == i6) {
                     i2 = (int)epz5.dims[flag ? 0 : 1];
                     fs = flag ? transpose(epz5.data, i2, i6) : epz5.data;
                     if (epj2.op.equals("Gemm") && epj2.inputs.size() > 2 && !epj2.inputs.get(2).isEmpty()) {
                        fs2 = requireInitializer(map, epj2, 2).data;
                     }
                     break;
                  }

                  throw new IllegalArgumentException("head shape");
               }

               throw new IllegalArgumentException("gemm attributes");
            case "Add":
               OnnxTensor epz2 = null;

               for (String text2 : epj2.inputs) {
                  if (map.containsKey(text2)) {
                     epz2 = (OnnxTensor)map.get(text2);
                  }
               }

               if (fs == null || fs2 != null || epz2 == null || epz2.data == null || epz2.data.length != i2) {
                  throw new IllegalArgumentException("add");
               }

               fs2 = epz2.data;
            case "Constant":
            case "Squeeze":
            case "Unsqueeze":
            case "Transpose":
            case "Reshape":
            case "Shape":
            case "Gather":
            case "Concat":
            case "ConstantOfShape":
            case "Slice":
            case "Identity":
            case "Cast":
            case "Dropout":
            case "LogSoftmax":
               break;
            default:
               throw new IllegalArgumentException("op " + epj2.op);
         }
      }

      if (fs != null && !list2.isEmpty() && i2 > 1) {
         CaptchaDigitNet eqc2 = new CaptchaDigitNet(i, j, i2);
         eqc2.layers.addAll(list2);
         eqc2.lstmLayers.addAll(list3);
         eqc2.headWeights = fs;
         eqc2.headBias = fs2 != null ? fs2 : new float[i2];
         eqc2.headInput = i6;
         return eqc2;
      } else {
         throw new IllegalArgumentException("incomplete graph");
      }
   }

   private static int flattenedSize(int i, int j) {
      if (j != 1) {
         throw new IllegalArgumentException("cnn height " + j);
      } else {
         return i;
      }
   }

   private static float[][] packLstmWeights(float[] fs, int i, int j, int k) {
      int i2 = 4 * j;
      float[][] fs2 = new float[i * k][i2];

      for (int i3 = 0; i3 < i; i3++) {
         for (int i4 = 0; i4 < i2; i4++) {
            int i5 = (i3 * i2 + i4) * k;

            for (int i6 = 0; i6 < k; i6++) {
               fs2[i3 * k + i6][i4] = fs[i5 + i6];
            }
         }
      }

      return fs2;
   }

   private static float[] transpose(float[] fs, int i, int j) {
      float[] fs2 = new float[fs.length];

      for (int i2 = 0; i2 < i; i2++) {
         for (int i3 = 0; i3 < j; i3++) {
            fs2[i3 * i + i2] = fs[i2 * j + i3];
         }
      }

      return fs2;
   }

   private static OnnxTensor requireInitializer(Map<String, OnnxTensor> map, ModelNode arg, int i) {
      OnnxTensor epz2 = i < arg.inputs.size() ? (OnnxTensor)map.get(arg.inputs.get(i)) : null;
      if (epz2 != null && epz2.data != null) {
         return epz2;
      } else {
         throw new IllegalArgumentException(arg.op + " input " + i);
      }
   }
}
