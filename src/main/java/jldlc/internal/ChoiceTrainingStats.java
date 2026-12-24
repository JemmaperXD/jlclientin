package jldlc.internal;

import java.util.ArrayList;
import java.util.List;

public final class ChoiceTrainingStats {
   public final List<ChoiceSample> list = new ArrayList<>();
   public int decisions;
   public int unmatched;
   public int single;
   public int below;
}
