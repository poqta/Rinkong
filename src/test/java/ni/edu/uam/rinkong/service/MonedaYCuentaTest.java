package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MonedaYCuentaTest {

    private static final BigDecimal TC = new BigDecimal("36.6243");

    @Test
    void conversionEntreDolaresYCordobas() {
        assertEquals(new BigDecimal("3662.43"), Moneda.aCordobas(new BigDecimal("100"), TC));
        assertEquals(new BigDecimal("27.30"), Moneda.aDolares(new BigDecimal("1000"), TC));
        assertEquals(new BigDecimal("0.00"), Moneda.aCordobas(BigDecimal.ZERO, TC));
    }

    @Test
    void formatoDeMontos() {
        assertEquals("US$ 1,234.50", Moneda.usd(new BigDecimal("1234.5")));
        assertEquals("C$ 45,210.75", Moneda.nio(new BigDecimal("45210.75")));
        assertEquals("US$ 0.00", Moneda.usd(null));
    }

    private static Reserva reserva(String estado) {
        Habitacion h = new Habitacion("101", "Doble", new BigDecimal("80.00"), "Disponible");
        h.setIdHabitacion(1L);
        Reserva r = new Reserva(h, new Huesped("Ana", "López", null, null, "DOC001"),
                LocalDate.of(2026, 12, 1), LocalTime.of(14, 0), LocalDate.of(2026, 12, 4), LocalTime.of(12, 0));
        r.setIdReserva(10L);
        r.setEstado(estado);
        return r;
    }

    @Test
    void cuentaConConsumosImpuestosYPagos() {
        Configuracion c = new Configuracion();          // IVA 15 %, INTUR 2 %, TC 36.6243
        List<Cargo> cargos = List.of(
                new Cargo(10L, "Restaurante", "Cena", 2, new BigDecimal("15.00")),   // 30.00
                new Cargo(10L, "Lavandería", "Camisas", 1, new BigDecimal("10.00"))); // 10.00
        List<Pago> pagos = List.of(new Pago(10L, Pago.NIO, new BigDecimal("3662.43"), c.getTipoCambio(),
                new BigDecimal("100.00"), "Efectivo", null));

        CuentaService.Cuenta cuenta = CuentaService.calcular(reserva(Reserva.EN_CURSO), cargos, pagos, c);
        assertEquals(3, cuenta.noches());
        assertEquals(new BigDecimal("240.00"), cuenta.hospedaje());   // 3 × 80
        assertEquals(new BigDecimal("40.00"), cuenta.extras());
        assertEquals(new BigDecimal("280.00"), cuenta.subtotal());
        assertEquals(new BigDecimal("42.00"), cuenta.iva());          // 15 % de 280
        assertEquals(new BigDecimal("4.80"), cuenta.intur());         // 2 % de 240 (solo hospedaje)
        assertEquals(new BigDecimal("326.80"), cuenta.total());
        assertEquals(new BigDecimal("100.00"), cuenta.pagado());
        assertEquals(new BigDecimal("226.80"), cuenta.saldo());
        assertEquals(new BigDecimal("8306.39"), cuenta.saldoNio());
        assertFalse(cuenta.pagada());
    }

    @Test
    void unaReservaCanceladaNoCobraHospedaje() {
        CuentaService.Cuenta cuenta = CuentaService.calcular(reserva(Reserva.CANCELADA), List.of(), List.of(), new Configuracion());
        assertEquals(new BigDecimal("0.00"), cuenta.total());
        assertTrue(cuenta.pagada());
    }

    @Test
    void elImporteDeUnCargoEsCantidadPorPrecio() {
        assertEquals(new BigDecimal("37.50"), new Cargo(1L, "Bar / Minibar", "Agua", 3, new BigDecimal("12.50")).getImporte());
    }

    @Test
    void validacionDeLaConfiguracion() {
        Configuracion c = new Configuracion();
        assertDoesNotThrow(() -> ConfiguracionService.validar(c));
        c.setTipoCambio(new BigDecimal("0.5"));
        assertThrows(IllegalArgumentException.class, () -> ConfiguracionService.validar(c));
        c.setTipoCambio(new BigDecimal("36.6"));
        c.setIva(new BigDecimal("80"));
        assertThrows(IllegalArgumentException.class, () -> ConfiguracionService.validar(c));
        c.setIva(new BigDecimal("15"));
        c.setNombreHotel(" ");
        assertThrows(IllegalArgumentException.class, () -> ConfiguracionService.validar(c));
        c.setNombreHotel("Hotel Ejemplo");
        c.setCorreo("malo@");
        assertThrows(IllegalArgumentException.class, () -> ConfiguracionService.validar(c));
    }

    @Test
    void losUsuariosInexistentesSeEnmascaranEnLaBitacora() {
        assertEquals("ad******", UsuarioService.enmascarar("admin123"));
        assertEquals("**", UsuarioService.enmascarar("x"));
    }
}
