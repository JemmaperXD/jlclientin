package jldlc.internal;

import java.util.EnumSet;
import java.util.Set;

public final class AutoMinePolicy {
   public Set<MineTier> tiers = EnumSet.allOf(MineTier.class);
   public long waitMs = 30000L;
   public long leadMs = 7000L;
   public long minMineMs = 25000L;
}
