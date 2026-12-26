package ru.gomax;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.*;
import android.os.Build;

/** Неофициальный клиент протокола: TLS + 10 байт заголовка + MessagePack. */
public class Max {
    static final String HOST = "api.oneme.ru";
    private final SSLSocketFactory tls;
    private SSLSocket sock; private DataInputStream in; private OutputStream out; private int seq;
    public Max(SSLSocketFactory f) { tls = f; }

    public boolean connected() { return sock != null && sock.isConnected() && !sock.isClosed(); }
    public void close() { try { if (sock != null) sock.close(); } catch (IOException e) {} sock = null; }

    public void connect(String deviceId) throws IOException {
        close();
        Socket raw = new Socket();
        raw.connect(new InetSocketAddress(HOST, 443), 15000);
        sock = (SSLSocket) tls.createSocket(raw, HOST, 443, true);
        sock.setSoTimeout(30000);
        sock.setEnabledProtocols(new String[]{"TLSv1.2"});
        sock.startHandshake();
        if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(HOST, sock.getSession())) {
            close(); throw new IOException("Чужой сертификат");
        }
        in = new DataInputStream(sock.getInputStream()); out = sock.getOutputStream();
        String osVersion = "Android " + Build.VERSION.RELEASE;
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
        String model = Build.MODEL == null ? "Unknown" : Build.MODEL;
        String locale = Locale.getDefault().toString();
        String timezone = TimeZone.getDefault().getID();
        String arch = Build.CPU_ABI == null ? "unknown" : Build.CPU_ABI;
        Map<String,Object> ua = map("deviceType","ANDROID", "appVersion","26.45.0",
            "osVersion",osVersion, "arch",arch, "timezone",timezone, "pushDeviceType","GCM",
            "locale",locale, "deviceName",(manufacturer + " " + model).trim(),
            "deviceLocale",locale, "buildNumber",6960);
        String hex = deviceId.replace("-", "");
        if (hex.length() < 16) throw new IOException("Некорректный идентификатор устройства");
        hex = hex.substring(0, 16);
        request(6, map("mt_instanceid", deviceId, "userAgent", ua,
            "clientSessionId", 1 + new Random().nextInt(70), "deviceId", hex));
    }

    public synchronized Map request(int opcode, Map payload) throws IOException {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream(); pack(new DataOutputStream(b), payload);
            ByteArrayOutputStream f = new ByteArrayOutputStream(); DataOutputStream d = new DataOutputStream(f);
            int s = seq = (seq + 1) & 0xFF;
            // Header: version:u8, cmd:u8, seq:u16, opcode:u16, payloadLength:u32.
            d.writeByte(10); d.writeByte(0); d.writeShort(s); d.writeShort(opcode); d.writeInt(b.size()); b.writeTo(d);
            out.write(f.toByteArray()); out.flush();
            while (true) {
                int version = in.readUnsignedByte();
                int cmd = in.readUnsignedByte();
                int rs = in.readUnsignedShort();
                int op = in.readUnsignedShort();
                int len = in.readInt();
                if (len < 0 || len > 16 * 1024 * 1024) throw new IOException("Некорректная длина ответа: " + len);
                byte[] data = new byte[len]; in.readFully(data);
                if (rs != s || op != opcode) continue;
                if (cmd == 0) continue;
                if (cmd != 1) {
                    Object er = data.length == 0 ? null : unpack(new DataInputStream(new ByteArrayInputStream(skipLeadingInts(data))));
                    throw new ServerError("MAX opcode " + opcode + " cmd=" + cmd + " response: " + String.valueOf(er));
                }
                Object r = data.length == 0 ? null : unpack(new DataInputStream(new ByteArrayInputStream(skipLeadingInts(data))));
                Map m = r instanceof Map ? (Map) r : new HashMap();
                return m;
            }
        } catch (ServerError e) { throw e; }
        catch (IOException e) { close(); throw e; }
        catch (RuntimeException e) { close(); throw new IOException("Сбой протокола: " + e); }
    }
    public static class ServerError extends IOException { ServerError(String s) { super(s); } }

    public static Map<String,Object> map(Object... kv) {
        Map<String,Object> m = new LinkedHashMap<String,Object>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    // MAX TCP responses prepend two MessagePack integers before the object.
    static byte[] skipLeadingInts(byte[] data) throws IOException {
        int p = 0;
        for (int n = 0; n < 2 && p < data.length; n++) {
            int t = data[p] & 255;
            if (t <= 0x7f || t >= 0xe0) p++;
            else if (t == 0xd0) p += 2;
            else if (t == 0xd1) p += 3;
            else if (t == 0xd2) p += 5;
            else if (t == 0xd3) p += 9;
            else break;
            if (p > data.length) throw new IOException("Повреждены служебные поля ответа MAX");
        }
        return Arrays.copyOfRange(data, p, data.length);
    }

    static byte[] lz4(byte[] s) {
        byte[] o = new byte[Math.max(64, s.length * 4)]; int i = 0, n = 0;
        while (i < s.length) {
            int t = s[i++] & 255, lit = t >> 4, x;
            if (lit == 15) do { x = s[i++] & 255; lit += x; } while (x == 255);
            o = grow(o, n + lit); System.arraycopy(s, i, o, n, lit); i += lit; n += lit;
            if (i >= s.length) break;
            int off = (s[i++] & 255) | (s[i++] & 255) << 8, len = t & 15;
            if (len == 15) do { x = s[i++] & 255; len += x; } while (x == 255);
            len += 4; o = grow(o, n + len);
            for (; len > 0; len--, n++) o[n] = o[n - off];
        }
        byte[] r = new byte[n]; System.arraycopy(o, 0, r, 0, n); return r;
    }
    private static byte[] grow(byte[] a, int need) {
        if (need <= a.length) return a;
        byte[] b = new byte[need * 2]; System.arraycopy(a, 0, b, 0, a.length); return b;
    }

    static void pack(DataOutputStream d, Object o) throws IOException {
        if (o == null) d.writeByte(0xc0);
        else if (o instanceof Boolean) d.writeByte((Boolean) o ? 0xc3 : 0xc2);
        else if (o instanceof Number) {
            long v = ((Number) o).longValue();
            if (v >= 0 && v < 128) d.writeByte((int) v);
            else if (v >= Integer.MIN_VALUE && v <= Integer.MAX_VALUE) { d.writeByte(0xd2); d.writeInt((int) v); }
            else { d.writeByte(0xd3); d.writeLong(v); }
        }
        else if (o instanceof String) { byte[] b = ((String) o).getBytes("UTF-8"); d.writeByte(0xdb); d.writeInt(b.length); d.write(b); }
        else if (o instanceof List) { d.writeByte(0xdd); d.writeInt(((List) o).size()); for (Object x : (List) o) pack(d, x); }
        else { Map<?,?> m = (Map<?,?>) o; d.writeByte(0xdf); d.writeInt(m.size());
            for (Map.Entry<?,?> e : m.entrySet()) { pack(d, e.getKey()); pack(d, e.getValue()); } }
    }
    static Object unpack(DataInputStream d) throws IOException {
        int t = d.readUnsignedByte();
        if (t < 0x80) return (long) t;
        if (t >= 0xe0) return (long) (byte) t;
        if (t < 0x90) return readMap(d, t & 15);
        if (t < 0xa0) return readList(d, t & 15);
        if (t < 0xc0) return str(d, t & 31);
        switch (t) {
            case 0xc0: return null; case 0xc2: return false; case 0xc3: return true;
            case 0xc4: return bytes(d, d.readUnsignedByte()); case 0xc5: return bytes(d, d.readUnsignedShort()); case 0xc6: return bytes(d, d.readInt());
            case 0xc7: return ext(d, d.readUnsignedByte()); case 0xc8: return ext(d, d.readUnsignedShort()); case 0xc9: return ext(d, d.readInt());
            case 0xca: return (double) d.readFloat(); case 0xcb: return d.readDouble();
            case 0xcc: return (long) d.readUnsignedByte(); case 0xcd: return (long) d.readUnsignedShort();
            case 0xce: return d.readInt() & 0xffffffffL; case 0xcf: case 0xd3: return d.readLong();
            case 0xd0: return (long) d.readByte(); case 0xd1: return (long) d.readShort(); case 0xd2: return (long) d.readInt();
            case 0xd4: return ext(d, 1); case 0xd5: return ext(d, 2); case 0xd6: return ext(d, 4); case 0xd7: return ext(d, 8); case 0xd8: return ext(d, 16);
            case 0xd9: return str(d, d.readUnsignedByte()); case 0xda: return str(d, d.readUnsignedShort()); case 0xdb: return str(d, d.readInt());
            case 0xdc: return readList(d, d.readUnsignedShort()); case 0xdd: return readList(d, d.readInt());
            case 0xde: return readMap(d, d.readUnsignedShort()); case 0xdf: return readMap(d, d.readInt());
        }
        throw new IOException("msgpack " + t);
    }
    private static byte[] bytes(DataInputStream d, int n) throws IOException { byte[] b = new byte[n]; d.readFully(b); return b; }
    private static Object ext(DataInputStream d, int n) throws IOException { d.readByte(); return bytes(d, n); }
    private static String str(DataInputStream d, int n) throws IOException { return new String(bytes(d, n), "UTF-8"); }
    private static List<Object> readList(DataInputStream d, int n) throws IOException {
        List<Object> l = new ArrayList<Object>(); while (n-- > 0) l.add(unpack(d)); return l; }
    private static Map<String,Object> readMap(DataInputStream d, int n) throws IOException {
        Map<String,Object> m = new LinkedHashMap<String,Object>(); while (n-- > 0) { String k = String.valueOf(unpack(d)); m.put(k, unpack(d)); } return m; }
}