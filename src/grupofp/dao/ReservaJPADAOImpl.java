package grupofp.dao;

import grupofp.modelo.Cliente;
import grupofp.modelo.Habitacion;
import grupofp.modelo.Hotel;
import grupofp.modelo.Reserva;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Persona 4: DAO de Reserva con JPA/Hibernate.
 * - Escrituras (crear, actualizar, eliminar) dentro de una transacción con commit/rollback.
 * - Consultas JPQL con JOIN FETCH de las habitaciones para evitar LazyInitializationException
 *   cuando se cierra el EntityManager.
 */
public class ReservaJPADAOImpl implements ReservaDAO {

    // JOIN FETCH: trae las habitaciones en la misma consulta (la lista es LAZY en la entidad)
    private static final String SELECT_BASE =
            "SELECT r FROM Reserva r "
                    + "JOIN FETCH r.cliente JOIN FETCH r.hotel LEFT JOIN FETCH r.habitaciones ";

    // Habitación ocupada si hay otra reserva que se solapa con [entrada, salida)
    private static final String JPQL_OCUPADA =
            "SELECT COUNT(r) FROM Reserva r JOIN r.habitaciones h "
                    + "WHERE h.idHabitacion = :idHabitacion AND r.idReserva <> :idReservaExcluir "
                    + "AND r.fechaEntrada < :salida AND r.fechaSalida > :entrada";

    @Override
    public void crearReserva(Reserva reserva) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            List<Habitacion> gestionadas = resolverHabitaciones(em, reserva);
            comprobarDisponibilidad(em, gestionadas, reserva, 0);

            // Referencias gestionadas por este EntityManager (evita entidades "detached")
            reserva.setCliente(em.getReference(Cliente.class, reserva.getCliente().getIdCliente()));
            reserva.setHotel(em.getReference(Hotel.class, reserva.getHotel().getIdHotel()));
            reserva.setHabitaciones(gestionadas);

            em.persist(reserva); // @PrePersist calcula noches e importe_total
            tx.commit();
        } catch (SQLException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } catch (PersistenceException e) {
            if (tx.isActive()) tx.rollback();
            throw new SQLException("Error al crear la reserva: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public Reserva obtenerReserva(int idReserva) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Reserva> resultado = em.createQuery(SELECT_BASE + "WHERE r.idReserva = :id", Reserva.class)
                    .setParameter("id", idReserva)
                    .getResultList();
            return resultado.isEmpty() ? null : completar(resultado).get(0);
        } catch (PersistenceException e) {
            throw new SQLException("Error al buscar la reserva: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public List<Reserva> obtenerTodasLasReservas() throws SQLException {
        return consultar("ORDER BY r.fechaEntrada, r.idReserva", null);
    }

    @Override
    public List<Reserva> obtenerReservasPorCliente(int idCliente) throws SQLException {
        return consultar("WHERE r.cliente.idCliente = :idCliente ORDER BY r.fechaEntrada, r.idReserva",
                q -> q.setParameter("idCliente", idCliente));
    }

    @Override
    public List<Reserva> obtenerReservasPorHotel(int idHotel) throws SQLException {
        return consultar("WHERE r.hotel.idHotel = :idHotel ORDER BY r.fechaEntrada, r.idReserva",
                q -> q.setParameter("idHotel", idHotel));
    }

    @Override
    public List<Reserva> obtenerReservasPorFechaEntrada(LocalDate fechaEntrada) throws SQLException {
        return consultar("WHERE r.fechaEntrada = :fecha ORDER BY r.idReserva",
                q -> q.setParameter("fecha", fechaEntrada));
    }

    @Override
    public List<Reserva> obtenerReservasPorFechaSalida(LocalDate fechaSalida) throws SQLException {
        return consultar("WHERE r.fechaSalida = :fecha ORDER BY r.idReserva",
                q -> q.setParameter("fecha", fechaSalida));
    }

    @Override
    public void actualizarReserva(Reserva reserva) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Reserva gestionada = em.find(Reserva.class, reserva.getIdReserva());
            if (gestionada == null) {
                throw new SQLException("No existe ninguna reserva con ID: " + reserva.getIdReserva());
            }

            List<Habitacion> nuevas = resolverHabitaciones(em, reserva);
            comprobarDisponibilidad(em, nuevas, reserva, reserva.getIdReserva());

            // Se copian a mano los campos editables (cliente y hotel no cambian al actualizar)
            gestionada.setFechaEntrada(reserva.getFechaEntrada());
            gestionada.setFechaSalida(reserva.getFechaSalida());
            gestionada.setCantidadPersonas(reserva.getCantidadPersonas());
            gestionada.setPrecioNoche(reserva.getPrecioNoche());
            gestionada.setNumeroHabitaciones(nuevas.size());
            gestionada.setHabitaciones(nuevas);

            tx.commit(); // @PreUpdate recalcula noches e importe_total
        } catch (SQLException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } catch (PersistenceException e) {
            if (tx.isActive()) tx.rollback();
            throw new SQLException("Error al actualizar la reserva: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public void eliminarReserva(int idReserva) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Reserva reserva = em.find(Reserva.class, idReserva);
            if (reserva != null) {
                em.remove(reserva); // borra también las filas de reserva_habitacion
            }
            tx.commit();
        } catch (PersistenceException e) {
            if (tx.isActive()) tx.rollback();
            throw new SQLException("Error al eliminar la reserva: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    // ---------------------------------------------------------------- auxiliares

    private List<Reserva> consultar(String finConsulta, Consumer<TypedQuery<Reserva>> parametros) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Reserva> query = em.createQuery(SELECT_BASE + finConsulta, Reserva.class);
            if (parametros != null) {
                parametros.accept(query);
            }
            return completar(query.getResultList());
        } catch (PersistenceException e) {
            throw new SQLException("Error al consultar las reservas: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    /** Rellena precioNoche y numeroHabitaciones (no se guardan en BD) de cada reserva leída. */
    private List<Reserva> completar(List<Reserva> reservas) {
        for (Reserva r : reservas) {
            r.recalcularTransitorios();
        }
        return reservas;
    }

    /**
     * Convierte las habitaciones que llegan del controlador en entidades gestionadas por este
     * EntityManager. Si solo traen número (sin id), se buscan por número + hotel.
     */
    private List<Habitacion> resolverHabitaciones(EntityManager em, Reserva reserva) throws SQLException {
        List<Habitacion> resultado = new ArrayList<>();
        for (Habitacion h : reserva.getHabitaciones()) {
            Habitacion gestionada = null;
            if (h.getIdHabitacion() > 0) {
                gestionada = em.find(Habitacion.class, h.getIdHabitacion());
            }
            if (gestionada == null) {
                List<Habitacion> encontradas = em.createQuery(
                                "SELECT h FROM Habitacion h WHERE h.numero = :numero AND h.hotel.idHotel = :idHotel",
                                Habitacion.class)
                        .setParameter("numero", h.getNumero())
                        .setParameter("idHotel", reserva.getHotel().getIdHotel())
                        .getResultList();
                if (encontradas.isEmpty()) {
                    throw new SQLException("No se encontró la habitación " + h.getNumero()
                            + " en el hotel " + reserva.getHotel().getIdHotel() + ".");
                }
                gestionada = encontradas.get(0);
            }
            resultado.add(gestionada);
        }
        return resultado;
    }

    private void comprobarDisponibilidad(EntityManager em, List<Habitacion> habitaciones,
                                         Reserva reserva, int idReservaExcluir) throws SQLException {
        for (Habitacion h : habitaciones) {
            Long solapes = em.createQuery(JPQL_OCUPADA, Long.class)
                    .setParameter("idHabitacion", h.getIdHabitacion())
                    .setParameter("idReservaExcluir", idReservaExcluir)
                    .setParameter("entrada", reserva.getFechaEntrada())
                    .setParameter("salida", reserva.getFechaSalida())
                    .getSingleResult();
            if (solapes > 0) {
                throw new SQLException("La habitación " + h.getNumero() + " ya está ocupada entre "
                        + reserva.getFechaEntrada() + " y " + reserva.getFechaSalida() + ".");
            }
        }
    }
}
