package grupofp.modelo;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reservas")
public class Reserva implements ICalculable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private int idReserva;

    @Column(name = "noches", nullable = false)
    private int noches;

    // No existen como columna: se derivan de importe_total y de las habitaciones
    @Transient
    private double precioNoche;

    @Transient
    private int numeroHabitaciones;

    @Column(name = "fecha_entrada", nullable = false)
    private LocalDate fechaEntrada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    @Column(name = "cantidad_personas", nullable = false)
    private int cantidadPersonas;

    // DECIMAL(10,2) en MySQL: BigDecimal para que hbm2ddl "validate" no falle por el tipo
    @Column(name = "importe_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal importeTotal = BigDecimal.ZERO;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_hotel", nullable = false)
    private Hotel hotel;

    // Tabla intermedia reserva_habitacion (LAZY: el DAO las carga con JOIN FETCH)
    @ManyToMany
    @JoinTable(name = "reserva_habitacion",
            joinColumns = @JoinColumn(name = "id_reserva"),
            inverseJoinColumns = @JoinColumn(name = "id_habitacion"))
    private List<Habitacion> habitaciones = new ArrayList<>();

    /** Constructor vacío exigido por JPA. */
    public Reserva() {
    }

    public Reserva(int idReserva, LocalDate fechaEntrada, LocalDate fechaSalida, int cantidadPersonas,
                   double precioNoche, int numeroHabitaciones, Cliente cliente, Hotel hotel,
                   List<Habitacion> habitaciones) {
        this.idReserva = idReserva;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.cantidadPersonas = cantidadPersonas;
        this.noches = calcularNoches(fechaEntrada, fechaSalida);
        this.precioNoche = precioNoche;
        this.numeroHabitaciones = numeroHabitaciones;
        this.cliente = cliente;
        this.hotel = hotel;
        this.habitaciones = habitaciones;
    }

    /**
     * Rellena los campos que no se guardan en BD (precioNoche y numeroHabitaciones)
     * a partir del importe total. Llamar con las habitaciones ya cargadas.
     */
    public void recalcularTransitorios() {
        this.numeroHabitaciones = habitaciones == null ? 0 : habitaciones.size();
        BigDecimal total = importeTotal == null ? BigDecimal.ZERO : importeTotal;
        this.precioNoche = (noches > 0 && numeroHabitaciones > 0)
                ? total.doubleValue() / (noches * numeroHabitaciones)
                : 0.0;
    }

    /** Deja importe_total y noches coherentes justo antes de insertar/actualizar. */
    @PrePersist
    @PreUpdate
    void sincronizarAntesDeGuardar() {
        this.noches = calcularNoches(fechaEntrada, fechaSalida);
        this.importeTotal = BigDecimal.valueOf(calcularImporte()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getImporteTotal() {
        return importeTotal;
    }

    private int calcularNoches(LocalDate entrada, LocalDate salida) {
        if (entrada == null || salida == null) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(entrada, salida);
    }

    public int getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(int idReserva) {
        this.idReserva = idReserva;
    }

    public int getNoches() {
        return noches;
    }

    public void setNoches(int noches) {
        this.noches = noches;
    }

    public double getPrecioNoche() {
        return precioNoche;
    }

    public void setPrecioNoche(double precioNoche) {
        this.precioNoche = precioNoche;
    }

    public int getNumeroHabitaciones() {
        return numeroHabitaciones;
    }

    public void setNumeroHabitaciones(int numeroHabitaciones) {
        this.numeroHabitaciones = numeroHabitaciones;
    }

    public LocalDate getFechaEntrada() {
        return fechaEntrada;
    }

    public void setFechaEntrada(LocalDate fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
        this.noches = calcularNoches(this.fechaEntrada, this.fechaSalida);
    }

    public LocalDate getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(LocalDate fechaSalida) {
        this.fechaSalida = fechaSalida;
        this.noches = calcularNoches(this.fechaEntrada, this.fechaSalida);
    }

    public int getCantidadPersonas() {
        return cantidadPersonas;
    }

    public void setCantidadPersonas(int cantidadPersonas) {
        this.cantidadPersonas = cantidadPersonas;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public void setHotel(Hotel hotel) {
        this.hotel = hotel;
    }

    public List<Habitacion> getHabitaciones() {
        return habitaciones;
    }

    public void setHabitaciones(List<Habitacion> habitaciones) {
        this.habitaciones = habitaciones;
    }

    @Override
    public double calcularImporte() {
        return noches * precioNoche * numeroHabitaciones;
    }
}