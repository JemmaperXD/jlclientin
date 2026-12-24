package jldlc.internal;

import java.io.IOException;

public interface UploadBytesSource {
   byte[] get() throws IOException;
}
