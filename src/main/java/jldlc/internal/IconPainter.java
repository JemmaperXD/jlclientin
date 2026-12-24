package jldlc.internal;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;

public final class IconPainter {
   private IconPainter() {
   }

   static void paint(Graphics2D graphics2D, Icons arg, int i, int j, float f, float g, float h) {
      graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      graphics2D.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      graphics2D.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      graphics2D.setColor(Color.WHITE);
      float f2 = f / 24.0F;
      float f3 = Math.max(g, h / f2);
      AffineTransform affineTransform = graphics2D.getTransform();
      graphics2D.translate(i, j);
      graphics2D.scale(f2, f2);
      graphics2D.setStroke(new BasicStroke(f3, 1, 1));

      for (Shape shape : arg.strokes()) {
         graphics2D.draw(shape);
      }

      for (Shape shape2 : arg.fills()) {
         graphics2D.fill(shape2);
      }

      graphics2D.setTransform(affineTransform);
   }
}
