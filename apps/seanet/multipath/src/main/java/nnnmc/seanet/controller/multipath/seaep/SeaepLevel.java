package nnnmc.seanet.controller.multipath.seaep;

import java.util.Arrays;

public enum SeaepLevel {
    GLOBAL,
    ENHANCE_C1,
    ENHANCE_C2,
    ENHANCE_LOCAL;

    public static int[] getValueArray() {
        return Arrays.stream(SeaepLevel.values()).mapToInt(Enum::ordinal).toArray();
    }

    public static SeaepLevel valueOf(int value) {
        return Arrays.stream(SeaepLevel.values())
                .filter(type -> type.ordinal() == value)
                .findAny().orElse(null);
    }
}
