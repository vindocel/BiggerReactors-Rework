package biggerreactorsrework.core.config.spec;

import biggerreactorsrework.core.util.NonnullDefault;

@NonnullDefault
public class ConfigSpecUtil {
    public static boolean isIntegral(Class<?> numberType) {
        return
                numberType == Byte.class || numberType == byte.class ||
                        numberType == Short.class || numberType == short.class ||
                        numberType == Integer.class || numberType == int.class ||
                        numberType == Long.class || numberType == long.class;
    }
    
    public static boolean isFloat(Class<?> numberType) {
        return
                numberType == Float.class || numberType == float.class ||
                        numberType == Double.class || numberType == double.class;
    }
}
