package compressors;

/**
 * Android replacement for the JNA wrapper around FuSoYa's Lunar Compress .dll.
 * The .dll only runs on Windows; {@link Gen2Cmp} only calls it there and otherwise
 * uses its pure-Java compressors, which is what happens on Android.
 */
public interface LunarCompressLibrary {
    int LC_LZ3_FORMAT = 2;
    int LC_LZ3_FORMAT2 = 0;

    LunarCompressLibrary INSTANCE = new LunarCompressLibrary() {
        @Override
        public int LunarRecompress(byte[] source, byte[] destination, int dataSize, int maxDataSize,
                                   int format, int format2) {
            throw new UnsupportedOperationException("Lunar Compress is not available on Android");
        }
    };

    int LunarRecompress(byte[] source, byte[] destination, int dataSize, int maxDataSize, int format, int format2);
}
