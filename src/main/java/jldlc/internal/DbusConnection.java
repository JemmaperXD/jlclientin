package jldlc.internal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Minimal pure-Java client for the D-Bus wire protocol over a unix session bus.
 * Implements only what the MPRIS integration needs: method calls with string
 * arguments, marshalling and demarshalling of the common value types
 * (including nested a{sv} dictionaries, with variants unwrapped to plain
 * values) and SASL EXTERNAL authentication.
 *
 * <p>Threading: {@link #call} and {@link #readMessage} are single-threaded
 * (the poller thread), while {@link #sendNoReply} may be invoked from any
 * thread concurrently.
 */
public final class DbusConnection implements AutoCloseable {
   private static final int MSG_METHOD_CALL = 1;
   private static final int MSG_METHOD_RETURN = 2;
   private static final int MSG_ERROR = 3;
   private static final int MSG_SIGNAL = 4;
   private static final int FLAG_NO_REPLY = 1;
   private static final int FLAG_NO_AUTO_START = 2;
   private static final long READ_TIMEOUT_MS = 4000L;

   private final SocketChannel channel;
   private final Selector selector;
   private final AtomicInteger serials = new AtomicInteger(1);
   private final Object writeLock = new Object();

   private DbusConnection(SocketChannel channel, Selector selector) {
      this.channel = channel;
      this.selector = selector;
   }

   public static final class DbusException extends IOException {
      public final String errorName;

      DbusException(String name) {
         super("dbus error: " + name);
         this.errorName = name;
      }
   }

   /** A received message with the header fields we care about. */
   static final class Message {
      int type;
      int flags;
      int serial;
      int replySerial;
      boolean little;
      String errorName;
      String signature;
      byte[] body;
   }

   // ------------------------------------------------------------------ connect

   /** Session bus socket path, or null when no usable transport exists. */
   public static String sessionBusPath() {
      String address = System.getenv("DBUS_SESSION_BUS_ADDRESS");
      if (address != null) {
         for (String part : address.split(";")) {
            if (part.startsWith("unix:path=")) {
               String path = part.substring("unix:path=".length());
               int comma = path.indexOf(',');
               if (comma >= 0) {
                  path = path.substring(0, comma);
               }

               if (!path.isEmpty()) {
                  return path;
               }
            }
         }
      }

      String runtimeDir = System.getenv("XDG_RUNTIME_DIR");
      if (runtimeDir != null && !runtimeDir.isEmpty()) {
         return runtimeDir.endsWith("/") ? runtimeDir + "bus" : runtimeDir + "/bus";
      }

      return null;
   }

   public static boolean available() {
      return sessionBusPath() != null;
   }

   public static DbusConnection connect() throws IOException {
      String path = sessionBusPath();
      if (path == null) {
         throw new IOException("no session bus address");
      }

      SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);
      channel.configureBlocking(false);
      Selector selector = channel.provider().openSelector();
      channel.register(selector, SelectionKey.OP_READ | SelectionKey.OP_WRITE);
      DbusConnection connection = new DbusConnection(channel, selector);

      channel.connect(UnixDomainSocketAddress.of(path));
      long deadline = System.nanoTime() + 3_000_000_000L;
      while (!channel.finishConnect()) {
         if (selector.select(500) == 0 && System.nanoTime() > deadline) {
            throw new IOException("connect timeout on " + path);
         }
      }

      try {
         connection.authenticate();
         connection.hello();
      } catch (IOException ioexception) {
         connection.close();
         throw ioexception;
      }

      return connection;
   }

   private void authenticate() throws IOException {
      String uid = readUid();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      out.write(0);
      out.write(("AUTH EXTERNAL " + hex(uid) + "\r\n").getBytes(StandardCharsets.US_ASCII));
      writeRaw(ByteBuffer.wrap(out.toByteArray()));

      String line = readLine();
      if (line == null || !line.startsWith("OK")) {
         throw new IOException("dbus auth rejected: " + line);
      }

      writeRaw(ByteBuffer.wrap("BEGIN\r\n".getBytes(StandardCharsets.US_ASCII)));
   }

   private static String readUid() {
      try {
         for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of("/proc/self/status"))) {
            if (line.startsWith("Uid:")) {
               String[] parts = line.substring(4).trim().split("\\s+");
               if (parts.length > 0 && !parts[0].isEmpty()) {
                  return parts[0];
               }
            }
         }
      } catch (IOException | RuntimeException ignored) {
      }

      String runtimeDir = System.getenv("XDG_RUNTIME_DIR");
      if (runtimeDir != null) {
         int idx = runtimeDir.lastIndexOf("/user/");
         if (idx >= 0) {
            String uid = runtimeDir.substring(idx + 6);
            if (!uid.isEmpty() && uid.chars().allMatch(Character::isDigit)) {
               return uid;
            }
         }
      }

      return "1000";
   }

   private static String hex(String decimalUid) {
      StringBuilder sb = new StringBuilder();
      for (byte b : decimalUid.getBytes(StandardCharsets.US_ASCII)) {
         sb.append(String.format("%02x", b));
      }

      return sb.toString();
   }

   private String readLine() throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ByteBuffer one = ByteBuffer.allocate(1);
      int last = -1;

      while (out.size() < 1024) {
         one.clear();
         int read = this.channel.read(one);
         if (read < 0) {
            throw new IOException("EOF during auth");
         }

         if (read == 0) {
            if (this.selector.select(READ_TIMEOUT_MS) == 0) {
               throw new IOException("timeout during auth");
            }

            continue;
         }

         byte b = one.get(0);
         out.write(b);
         if (b == '\n' && last == '\r') {
            return out.toString(StandardCharsets.US_ASCII).trim();
         }

         last = b;
      }

      throw new IOException("auth line too long");
   }

   private void hello() throws IOException {
      int serial = this.serials.getAndIncrement();
      byte[] message = buildMethodCall(
         serial, "org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "Hello", "", new byte[0], false
      );
      synchronized (this.writeLock) {
         writeRaw(ByteBuffer.wrap(message));
      }
      Message reply = readMessage();
      if (reply.type == MSG_ERROR) {
         throw new IOException("Hello failed: " + reply.errorName);
      }
   }

   // ------------------------------------------------------------------ calls

   /** Invokes a method call and waits for the matching reply. Poller thread only. */
   public Object call(String destination, String path, String interfaceName, String member, String signature, String... args)
      throws IOException {
      int serial = this.serials.getAndIncrement();
      byte[] body = marshalBody(signature, args);
      byte[] message = buildMethodCall(serial, destination, path, interfaceName, member, signature, body, false);
      synchronized (this.writeLock) {
         writeRaw(ByteBuffer.wrap(message));
      }

      while (true) {
         Message reply = readMessage();
         if (reply.replySerial == serial) {
            if (reply.type == MSG_ERROR) {
               throw new DbusException(reply.errorName);
            }

            return reply.signature == null || reply.signature.isEmpty()
               ? null
               : readBody(reply.signature, reply.body, reply.little);
         }
      }
   }

   /** Fire-and-forget method call; safe from any thread. */
   public void sendNoReply(String destination, String path, String interfaceName, String member) {
      try {
         int serial = this.serials.getAndIncrement();
         byte[] message = buildMethodCall(
            serial, destination, path, interfaceName, member, "", new byte[0], true
         );
         synchronized (this.writeLock) {
            writeRaw(ByteBuffer.wrap(message));
         }
      } catch (IOException ioexception) {
         // best effort: the poller reconnects on its next cycle if the bus died
      }
   }

   /** Lists every well-known and unique name currently on the bus. */
   public List<String> listNames() throws IOException {
      Object reply = this.call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "ListNames", "");
      if (!(reply instanceof List<?> list)) {
         throw new IOException("unexpected ListNames reply");
      }

      List<String> names = new ArrayList<>();
      for (Object o : list) {
         if (o instanceof String s) {
            names.add(s);
         }
      }

      return names;
   }

   /** org.freedesktop.DBus.Properties.Get, decoded to a plain value. */
   public Object getProperty(String destination, String path, String interfaceName, String property) throws IOException {
      return this.call(destination, path, "org.freedesktop.DBus.Properties", "Get", "ss", interfaceName, property);
   }

   /** org.freedesktop.DBus.Properties.GetAll, decoded into a plain map. */
   public Map<String, Object> getAll(String destination, String path, String interfaceName) throws IOException {
      Object reply = this.call(
         destination, path, "org.freedesktop.DBus.Properties", "GetAll", "s", interfaceName
      );
      if (!(reply instanceof Map<?, ?> map)) {
         throw new IOException("unexpected GetAll reply");
      }

      Map<String, Object> result = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : map.entrySet()) {
         if (entry.getKey() instanceof String key) {
            result.put(key, entry.getValue());
         }
      }

      return result;
   }

   // ------------------------------------------------------------------ wire format

   private static byte[] buildMethodCall(
      int serial, String destination, String path, String interfaceName, String member, String signature, byte[] body,
      boolean noReply
   ) {
      Writer fields = new Writer(16);
      fields.field(1, 'o', path);
      fields.field(2, 's', interfaceName);
      fields.field(3, 's', member);
      fields.field(6, 's', destination);
      if (!signature.isEmpty()) {
         byte[] sig = signature.getBytes(StandardCharsets.US_ASCII);
         fields.align(8);
         fields.write(8);
         fields.write(1);
         fields.write('g');
         fields.write(0);
         fields.write(sig.length);
         fields.write(sig);
         fields.write(0);
      }

      byte[] fieldBytes = fields.toByteArray();
      int pad = alignPad(16 + fieldBytes.length, 8);

      Writer header = new Writer(0);
      header.write('l');
      header.write(MSG_METHOD_CALL);
      header.write(noReply ? FLAG_NO_REPLY | FLAG_NO_AUTO_START : FLAG_NO_AUTO_START);
      header.write(1);
      header.u32(body.length);
      header.u32(serial);
      header.u32(fieldBytes.length);
      header.write(fieldBytes);
      for (int i = 0; i < pad; i++) {
         header.write(0);
      }

      header.write(body);
      return header.toByteArray();
   }

   private static byte[] marshalBody(String signature, String... args) {
      Writer writer = new Writer(0);
      int argIndex = 0;

      for (int i = 0; i < signature.length(); i++) {
         char c = signature.charAt(i);
         if (c != 's' && c != 'o' && c != 'g') {
            throw new IllegalArgumentException("unsupported body signature: " + signature);
         }

         String value = argIndex < args.length ? args[argIndex++] : "";
         if (c == 'g') {
            byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
            writer.write(bytes.length);
            writer.write(bytes);
            writer.write(0);
         } else {
            writer.string(value);
         }
      }

      return writer.toByteArray();
   }

   /** Blocking write; does not touch the selector so it stays safe next to concurrent readers. */
   private void writeRaw(ByteBuffer buffer) throws IOException {
      long deadline = System.nanoTime() + 4_000_000_000L;

      while (buffer.hasRemaining()) {
         int written = this.channel.write(buffer);
         if (written == 0) {
            if (System.nanoTime() > deadline) {
               throw new IOException("dbus write timeout");
            }

            try {
               Thread.sleep(2L);
            } catch (InterruptedException interruptedexception) {
               Thread.currentThread().interrupt();
               throw new IOException("dbus write interrupted");
            }
         }
      }
   }

   private Message readMessage() throws IOException {
      ByteBuffer head = readFully(16);
      byte[] headerBytes = new byte[16];
      head.get(headerBytes);
      boolean little = headerBytes[0] == 'l';
      Reader reader = new Reader(headerBytes, little);
      reader.position = 4;
      int bodyLength = (int)reader.u32();
      int serial = (int)reader.u32();
      int fieldsLength = (int)reader.u32();
      int fieldsEnd = 16 + fieldsLength;
      int bodyStart = fieldsEnd + alignPad(fieldsEnd, 8);

      ByteBuffer rest = readFully(bodyStart - 16 + bodyLength);
      byte[] whole = new byte[bodyStart + bodyLength];
      System.arraycopy(headerBytes, 0, whole, 0, 16);
      rest.get(whole, 16, whole.length - 16);

      Message message = new Message();
      message.type = whole[1] & 0xFF;
      message.flags = whole[2] & 0xFF;
      message.serial = serial;
      message.little = little;

      Reader fields = new Reader(whole, little);
      fields.position = 16;
      while (fields.position < fieldsEnd) {
         fields.align(8);
         if (fields.position >= fieldsEnd) {
            break;
         }

         int code = fields.readByte();
         String variantSignature = fields.signature();
         Object value = fields.readValue(variantSignature, 0);
         switch (code) {
            case 4 -> message.errorName = value instanceof String s ? s : null;
            case 5 -> message.replySerial = (int)(long)value;
            case 8 -> message.signature = value instanceof String s ? s : null;
            default -> {
            }
         }
      }

      message.body = new byte[bodyLength];
      System.arraycopy(whole, bodyStart, message.body, 0, bodyLength);
      return message;
   }

   private static Object readBody(String signature, byte[] body, boolean little) {
      try {
         Reader bodyReader = new Reader(body, little);
         return bodyReader.readValue(signature, 0);
      } catch (RuntimeException runtimeexception) {
         return null;
      }
   }

   private ByteBuffer readFully(int count) throws IOException {
      ByteBuffer buffer = ByteBuffer.allocate(count);
      long deadline = System.nanoTime() + READ_TIMEOUT_MS * 1_000_000L;

      while (buffer.hasRemaining()) {
         int read = this.channel.read(buffer);
         if (read < 0) {
            throw new IOException("EOF from dbus");
         }

         if (read == 0) {
            this.selector.selectedKeys().clear();
            long left = deadline - System.nanoTime();
            if (left <= 0 || this.selector.select(left / 1_000_000L + 1) == 0) {
               throw new IOException("dbus read timeout");
            }
         }
      }

      buffer.flip();
      return buffer;
   }

   private static int alignPad(int value, int alignment) {
      int rest = value % alignment;
      return rest == 0 ? 0 : alignment - rest;
   }

   // ------------------------------------------------------------------ marshaller

   static final class Writer {
      private final ByteArrayOutputStream out = new ByteArrayOutputStream();
      private final int virtualStart;

      Writer(int virtualStart) {
         this.virtualStart = virtualStart;
      }

      void write(int b) {
         this.out.write(b);
      }

      void write(byte[] bytes) {
         this.out.write(bytes, 0, bytes.length);
      }

      void align(int alignment) {
         while ((this.virtualStart + this.out.size()) % alignment != 0) {
            this.out.write(0);
         }
      }

      void u32(int value) {
         this.align(4);
         this.out.write(value & 0xFF);
         this.out.write(value >>> 8 & 0xFF);
         this.out.write(value >>> 16 & 0xFF);
         this.out.write(value >>> 24 & 0xFF);
      }

      void string(String value) {
         byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
         this.u32(bytes.length);
         this.write(bytes);
         this.write(0);
      }

      /** Appends one (yv) header field struct. */
      void field(int code, char signatureChar, String value) {
         this.align(8);
         this.write(code);
         this.write(1);
         this.write(signatureChar);
         this.write(0);
         if (signatureChar == 'g') {
            byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
            this.write(bytes.length);
            this.write(bytes);
            this.write(0);
         } else {
            this.string(value);
         }
      }

      byte[] toByteArray() {
         return this.out.toByteArray();
      }
   }

   // ------------------------------------------------------------------ demarshaller

   /**
    * Reads D-Bus values. Variants are unwrapped to their contained value;
    * arrays of dict entries are returned as LinkedHashMap&lt;String,Object&gt;.
    */
   static final class Reader {
      final byte[] buffer;
      final boolean little;
      int position;

      Reader(byte[] buffer, boolean little) {
         this.buffer = buffer;
         this.little = little;
      }

      int readByte() {
         return this.buffer[this.position++] & 0xFF;
      }

      void align(int alignment) {
         int rest = this.position % alignment;
         if (rest != 0) {
            this.position += alignment - rest;
         }
      }

      long u32() {
         this.align(4);
         int p = this.position;
         this.position += 4;
         int b0 = this.buffer[p] & 0xFF;
         int b1 = this.buffer[p + 1] & 0xFF;
         int b2 = this.buffer[p + 2] & 0xFF;
         int b3 = this.buffer[p + 3] & 0xFF;
         long packed = this.little ? b0 | b1 << 8 | b2 << 16 | b3 << 24 : b3 | b2 << 8 | b1 << 16 | b0 << 24;
         return packed & 0xFFFFFFFFL;
      }

      long i64() {
         this.align(8);
         int p = this.position;
         this.position += 8;
         long result = 0L;

         for (int i = 0; i < 8; i++) {
            int b = this.buffer[this.little ? p + 7 - i : p + i] & 0xFF;
            result = result << 8 | (long)b;
         }

         return result;
      }

      double f64() {
         return Double.longBitsToDouble(this.i64());
      }

      String string() {
         int length = (int)this.u32();
         int p = this.position;
         this.position += length;
         String s = new String(this.buffer, p, length, StandardCharsets.UTF_8);
         this.position++;
         return s;
      }

      String signature() {
         int length = this.readByte();
         int p = this.position;
         this.position += length;
         String s = new String(this.buffer, p, length, StandardCharsets.US_ASCII);
         this.position++;
         return s;
      }

      Object readValue(String signature, int from) {
         char c = signature.charAt(from);
         switch (c) {
            case 'y':
               return this.readByte();
            case 'b':
               return this.u32() != 0L;
            case 'n':
            case 'q':
               this.align(2);
               int shortPos = this.position;
               this.position += 2;
               return (int)(short)(this.buffer[shortPos] & 0xFF | (this.buffer[shortPos + 1] & 0xFF) << 8);
            case 'i':
            case 'u':
            case 'h':
               return this.u32();
            case 'x':
            case 't':
               return this.i64();
            case 'd':
               return this.f64();
            case 's':
            case 'o':
               return this.string();
            case 'g':
               return this.signature();
            case 'v': {
               String variantSignature = this.signature();
               return this.readValue(variantSignature, 0);
            }
            case 'a': {
               String element = completeType(signature, from + 1);
               long length = this.u32();
               this.align(alignmentOf(element));
               int end = this.position + (int)length;
               if (element.charAt(0) == '{') {
                  Map<String, Object> map = new LinkedHashMap<>();
                  while (this.position < end) {
                     this.align(8);
                     Object key = this.readValue(completeType(element, 1), 0);
                     Object value = this.readValue(completeType(element, memberEnd(element, 1)), 0);
                     if (key instanceof String s) {
                        map.put(s, value);
                     }
                  }

                  this.position = end;
                  return map;
               }

               List<Object> list = new ArrayList<>();
               while (this.position < end) {
                  list.add(this.readValue(element, 0));
               }

               this.position = end;
               return list;
            }
            case '(':
            case '{': {
               this.align(8);
               char close = c == '(' ? ')' : '}';
               List<Object> members = new ArrayList<>();
               int member = from + 1;
               while (signature.charAt(member) != close) {
                  String memberType = completeType(signature, member);
                  members.add(this.readValue(memberType, 0));
                  member += memberType.length();
               }

               return members;
            }
            default:
               throw new IllegalArgumentException("unsupported signature char '" + c + "' in " + signature);
         }
      }

      /** Single complete type starting at {@code from}; used to split struct members. */
      static String completeType(String signature, int from) {
         char c = signature.charAt(from);
         switch (c) {
            case 'a':
               return "a" + completeType(signature, from + 1);
            case '(': {
               int depth = 1;
               int i = from + 1;
               while (depth > 0) {
                  char d = signature.charAt(i);
                  if (d == '(') {
                     depth++;
                  } else if (d == ')') {
                     depth--;
                  }

                  i++;
               }

               return signature.substring(from, i);
            }
            case '{': {
               int i = from + 1;
               while (signature.charAt(i) != '}') {
                  i++;
               }

               return signature.substring(from, i + 1);
            }
            default:
               return signature.substring(from, from + 1);
         }
      }

      /** Position just after the first complete type inside a dict entry signature. */
      static int memberEnd(String dictSignature, int from) {
         String first = completeType(dictSignature, from);
         return from + first.length();
      }

      static int alignmentOf(String type) {
         switch (type.charAt(0)) {
            case 'y':
            case 'g':
               return 1;
            case 'n':
            case 'q':
               return 2;
            case 'a':
               return alignmentOf(type.substring(1));
            case '(':
            case '{':
               return 8;
            case 'v':
               return 1;
            default:
               return 4;
         }
      }
   }

   @Override
   public void close() {
      try {
         this.selector.close();
      } catch (IOException ignored) {
      }

      try {
         this.channel.close();
      } catch (IOException ignored) {
      }
   }
}
