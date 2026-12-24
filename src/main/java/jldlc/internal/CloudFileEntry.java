package jldlc.internal;

import java.util.Map;

public final class CloudFileEntry {
   private final String fileKey;
   private final long byteSize;
   private final long uploadedAt;
   private final Map<String, String> metaMap;

   public CloudFileEntry(String key, long size, long uploaded, Map<String, String> meta) {
      this.fileKey = key;
      this.byteSize = size;
      this.uploadedAt = uploaded;
      this.metaMap = meta;
   }

   public String key() {
      return this.fileKey;
   }

   public long size() {
      return this.byteSize;
   }

   public long uploaded() {
      return this.uploadedAt;
   }

   public Map<String, String> meta() {
      return this.metaMap;
   }
}
