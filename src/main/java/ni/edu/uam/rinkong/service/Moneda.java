package ni.edu.uam.rinkong.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Conversión y formato de dinero entre dólares (US$) y córdobas (C$).
 * Los precios del sistema se guardan en US$; el tipo de cambio dice
 * cuántos córdobas vale un dólar.
 */
public final class Moneda {

    private static final DecimalFormatSymbols SIMBOLOS = DecimalFormatSymbols.getInstance(Locale.US);

    private Moneda() {
    }

    /** US$ -> C$ (redondeado a centavos). */
    public static BigDecimal aCordobas(BigDecimal usd, BigDecimal tipoCambio) {
        if (usd == null) return BigDecimal.ZERO;
        return usd.multiply(tipoCambio).setScale(2, RoundingMode.HALF_UP);
    }

    /** C$ -> US$ (redondeado a centavos). */
    public static BigDecimal aDolares(BigDecimal cordobas, BigDecimal tipoCambio) {
        if (cordobas == null) return BigDecimal.ZERO;
        return cordobas.divide(tipoCambio, 2, RoundingMode.HALF_UP);
    }

    /** Ej. "US$ 1,234.50" */
    public static String usd(BigDecimal monto) {
        return "US$ " + formato(monto);
    }

    /** Ej. "C$ 45,210.75" */
    public static String nio(BigDecimal monto) {
        return "C$ " + formato(monto);
    }

    /** Ej. "US$ 85.00 · C$ 3,113.07" (o solo dólares si se desactivó mostrar córdobas). */
    public static String ambos(BigDecimal usd) {
        var c = ConfiguracionService.actual();
        if (!c.isMostrarCordobas()) return usd(usd);
        return usd(usd) + " · " + nio(aCordobas(usd, c.getTipoCambio()));
    }

    /** Equivalente en córdobas con el tipo de cambio configurado. */
    public static String enCordobas(BigDecimal usd) {
        return nio(aCordobas(usd, ConfiguracionService.actual().getTipoCambio()));
    }

    public static String formato(BigDecimal monto) {
        DecimalFormat f = new DecimalFormat("#,##0.00", SIMBOLOS);
        return f.format(monto == null ? BigDecimal.ZERO : monto);
    }
}
