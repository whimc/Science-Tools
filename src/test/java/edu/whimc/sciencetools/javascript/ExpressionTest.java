package edu.whimc.sciencetools.javascript;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class ExpressionTest {

    @Test
    void subtractingNegativeCoordinatesAndValuesIsValidJavaScript() {
        JSContext context = JSContext.create(new Location(null, -2, -60, -4), -9);
        assertEquals(154.0, new JSNumericExpression("94-{Y}").evaluate(context));
        assertEquals(17.0, new JSNumericExpression("{X}*{Z}-{VAL}").evaluate(context));
    }
}
