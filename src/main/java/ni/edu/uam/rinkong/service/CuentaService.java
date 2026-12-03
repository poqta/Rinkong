package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.CuentaDAO;
import ni.edu.uam.rinkong.model.Cargo;
import ni.edu.uam.rinkong.model.Configuracion;
import ni.edu.uam.rinkong.model.Pago;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.seguridad.Auditoria;
import ni.edu.uam.rinkong.seguridad.Sesion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cuenta (folio) del huésped: hospedaje + consumos extra + impuestos − pagos.
 *
 * Reglas:
 * - Los precios están en US$ y NO incluyen impuestos.
 * - El IVA se aplica a todo (hospedaje + consumos); el impuesto de turismo (INTUR), solo al hospedaje.
 * - Se puede pagar en US$ o en C$; en efectivo se calcula el vuelto.
 */
public class CuentaService {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final CuentaDAO dao = new CuentaDAO();
    private final ReservaService reservaService = new ReservaService();

    /** Resultado del cálculo de la cuenta. Todos los montos en US$ salvo los que dicen "Nio". */
    public record Cuenta(Reserva reserva, long noches, BigDecimal hospedaje,
                         List<Cargo> cargos, BigDecimal extras, BigDecimal subtotal,
                         BigDecimal ivaPorcentaje, BigDecimal iva,
                         BigDecimal inturPorcentaje, BigDecimal intur,
                         BigDecimal total, List<Pago> pagos, BigDecimal pagado, BigDecimal saldo,
                         BigDecimal tipoCambio) {

        public BigDecimal totalNio() {
            return Moneda.aCordobas(total, tipoCambio);
        }

        public BigDecimal saldoNio() {
            return Moneda.aCordobas(saldo, tipoCambio);
        }

        public boolean pagada() {
            return saldo.signum() <= 0;
        }
    }

    /** Resultado de cobrar: el pago guardado, el vuelto (en la moneda recibida) y la cuenta actualizada. */
    public record ResultadoPago(Pago pago, BigDecimal vuelto, Cuenta cuenta) {
    }

    // ================================================================ CÁLCULO

    /** Cuenta actual de una reserva (lee cargos y pagos de la base). */
    public Cuenta cuenta(Long idReserva) {
        Reserva r = reservaService.buscarPorId(idReserva);
        if (r == null) {
            throw new IllegalArgumentException("La reserva ya no existe");
        }
        return calcular(r, dao.cargos(idReserva), dao.pagos(idReserva), ConfiguracionService.actual());
    }

    /** Cálculo puro de la cuenta (sin base de datos; se prueba con JUnit). */
    public static Cuenta calcular(Reserva r, List<Cargo> cargos, List<Pago> pagos, Configuracion c) {
        long noches = EstadisticaService.noches(r);
        BigDecimal hospedaje = Reserva.CANCELADA.equals(r.getEstado())
                ? BigDecimal.ZERO
                : EstadisticaService.total(r).setScale(2, RoundingMode.HALF_UP);
        BigDecimal extras = cargos.stream().map(Cargo::getImporte).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = hospedaje.add(extras);
        BigDecimal iva = porcentaje(subtotal, c.getIva());
        BigDecimal intur = porcentaje(hospedaje, c.getImpuestoTurismo());
        BigDecimal total = subtotal.add(iva).add(intur);
        BigDecimal pagado = pagos.stream().map(Pago::getMontoUsd).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new Cuenta(r, noches, hospedaje, cargos, extras, subtotal, c.getIva(), iva,
                c.getImpuestoTurismo(), intur, total, pagos, pagado, total.subtract(pagado), c.getTipoCambio());
    }

    private static BigDecimal porcentaje(BigDecimal base, BigDecimal pct) {
        return base.multiply(pct).divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    /**
     * Saldo pendiente (US$) de varias reservas con dos consultas, para el panel de inicio.
     * Solo se calculan las reservas que se le pasan.
     */
    public Map<Long, BigDecimal> saldos(List<Reserva> reservas) {
        Map<Long, BigDecimal> extras = dao.extrasPorReserva();
        Map<Long, BigDecimal> pagado = dao.pagadoPorReserva();
        Configuracion c = ConfiguracionService.actual();
        Map<Long, BigDecimal> saldos = new HashMap<>();
        for (Reserva r : reservas) {
            BigDecimal hospedaje = EstadisticaService.total(r);
            BigDecimal ext = extras.getOrDefault(r.getIdReserva(), BigDecimal.ZERO);
            BigDecimal subtotal = hospedaje.add(ext);
            BigDecimal total = subtotal.add(porcentaje(subtotal, c.getIva())).add(porcentaje(hospedaje, c.getImpuestoTurismo()));
            saldos.put(r.getIdReserva(), total.subtract(pagado.getOrDefault(r.getIdReserva(), BigDecimal.ZERO)));
        }
        return saldos;
    }

    // ================================================================ CARGOS

    /** Agrega un consumo a la cuenta. */
    public Cargo agregarCargo(Long idReserva, String categoria, String concepto, int cantidad, BigDecimal precioUsd) {
        Reserva r = reservaService.buscarPorId(idReserva);
        if (r == null) throw new IllegalArgumentException("La reserva ya no existe");
        if (Reserva.CANCELADA.equals(r.getEstado())) {
            throw new IllegalArgumentException("No se pueden agregar consumos a una reserva cancelada");
        }
        if (Reserva.FINALIZADA.equals(r.getEstado()) && !Sesion.esAdministrador()) {
            throw new IllegalArgumentException("La reserva ya está finalizada: solo un Administrador puede agregar consumos");
        }
        if (categoria == null || !Cargo.CATEGORIAS.contains(categoria)) {
            throw new IllegalArgumentException("Seleccione la categoría del consumo");
        }
        if (concepto == null || concepto.isBlank()) {
            throw new IllegalArgumentException("Escriba el concepto (ej. Cena para 2)");
        }
        if (concepto.strip().length() > 150) {
            throw new IllegalArgumentException("El concepto es demasiado largo");
        }
        if (cantidad < 1 || cantidad > 999) {
            throw new IllegalArgumentException("La cantidad debe estar entre 1 y 999");
        }
        if (precioUsd == null || precioUsd.signum() <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero");
        }
        Cargo cargo = new Cargo(idReserva, categoria, concepto.strip(), cantidad, precioUsd.setScale(2, RoundingMode.HALF_UP));
        cargo.setUsuario(usuarioActual());
        dao.guardar(cargo);
        Auditoria.registrar(Auditoria.CARGO, Auditoria.CUENTA, idReserva,
                "Reserva #" + idReserva + " · " + categoria + ": " + cargo.getConcepto() + " × " + cantidad
                        + " = " + Moneda.usd(cargo.getImporte()));
        return cargo;
    }

    /** Quita un consumo cargado por error (solo Administrador). */
    public void anularCargo(Cargo cargo) {
        Sesion.exigirAdministrador();
        dao.eliminarCargo(cargo.getIdCargo());
        Auditoria.registrar(Auditoria.ANULACION, Auditoria.CUENTA, cargo.getIdReserva(),
                "Consumo anulado · Reserva #" + cargo.getIdReserva() + " · " + cargo.getConcepto()
                        + " · " + Moneda.usd(cargo.getImporte()));
    }

    // ================================================================ PAGOS

    /**
     * Registra un pago. Si se recibe más que el saldo (solo en efectivo), se aplica el saldo
     * y se devuelve el vuelto en la misma moneda.
     *
     * @param moneda   Pago.USD o Pago.NIO
     * @param recibido monto entregado por el huésped, en esa moneda
     */
    public ResultadoPago cobrar(Long idReserva, String moneda, BigDecimal recibido, String metodo, String referencia) {
        Cuenta cuenta = cuenta(idReserva);
        if (Reserva.CANCELADA.equals(cuenta.reserva().getEstado())) {
            throw new IllegalArgumentException("La reserva está cancelada");
        }
        if (cuenta.pagada()) {
            throw new IllegalArgumentException("La cuenta ya está pagada");
        }
        if (!Pago.USD.equals(moneda) && !Pago.NIO.equals(moneda)) {
            throw new IllegalArgumentException("Seleccione la moneda (US$ o C$)");
        }
        if (metodo == null || !Pago.METODOS.contains(metodo)) {
            throw new IllegalArgumentException("Seleccione el método de pago");
        }
        if (recibido == null || recibido.signum() <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor que cero");
        }
        recibido = recibido.setScale(2, RoundingMode.HALF_UP);

        BigDecimal tc = cuenta.tipoCambio();
        boolean enDolares = Pago.USD.equals(moneda);
        BigDecimal saldoEnMoneda = enDolares ? cuenta.saldo() : cuenta.saldoNio();

        BigDecimal aplicado;     // en la moneda del pago
        BigDecimal aplicadoUsd;
        BigDecimal vuelto = BigDecimal.ZERO;
        if (recibido.compareTo(saldoEnMoneda) >= 0) {
            if (!"Efectivo".equals(metodo) && recibido.compareTo(saldoEnMoneda) > 0) {
                throw new IllegalArgumentException("Con tarjeta o transferencia no se puede cobrar más que el saldo ("
                        + (enDolares ? Moneda.usd(saldoEnMoneda) : Moneda.nio(saldoEnMoneda)) + ")");
            }
            aplicado = saldoEnMoneda;
            aplicadoUsd = cuenta.saldo();
            vuelto = recibido.subtract(saldoEnMoneda);
        } else {
            aplicado = recibido;
            aplicadoUsd = enDolares ? recibido : Moneda.aDolares(recibido, tc);
        }

        String ref = referencia == null || referencia.isBlank() ? null : referencia.strip();
        if (ref != null && ref.length() > 60) ref = ref.substring(0, 60);
        Pago pago = new Pago(idReserva, moneda, aplicado, tc, aplicadoUsd, metodo, ref);
        pago.setUsuario(usuarioActual());
        dao.guardar(pago);

        Auditoria.registrar(Auditoria.PAGO, Auditoria.CUENTA, idReserva,
                "Reserva #" + idReserva + " · " + (enDolares ? Moneda.usd(aplicado) : Moneda.nio(aplicado)
                        + " (" + Moneda.usd(aplicadoUsd) + ")") + " · " + metodo + (ref == null ? "" : " · Ref. " + ref));
        return new ResultadoPago(pago, vuelto, cuenta(idReserva));
    }

    /** Anula un pago registrado por error (solo Administrador). */
    public void anularPago(Pago pago) {
        Sesion.exigirAdministrador();
        dao.eliminarPago(pago.getIdPago());
        Auditoria.registrar(Auditoria.ANULACION, Auditoria.CUENTA, pago.getIdReserva(),
                "Pago anulado · Reserva #" + pago.getIdReserva() + " · "
                        + (Pago.USD.equals(pago.getMoneda()) ? Moneda.usd(pago.getMonto()) : Moneda.nio(pago.getMonto()))
                        + " · " + pago.getMetodo());
    }

    private static String usuarioActual() {
        return Sesion.getUsuario() == null ? "sistema" : Sesion.getUsuario().getUsuario();
    }
}
