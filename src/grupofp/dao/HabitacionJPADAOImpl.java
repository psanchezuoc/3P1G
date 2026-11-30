package grupofp.dao;

import grupofp.modelo.Habitacion;
import grupofp.modelo.Hotel;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.StoredProcedureQuery;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class HabitacionJPADAOImpl implements HabitacionDAO {

    @Override
    public void crearHabitacion(Habitacion habitacion, int idHotel) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            habitacion.setHotel(em.getReference(Hotel.class, idHotel));
            em.persist(habitacion);
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new SQLException("Error al crear la habitación con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public Habitacion obtenerHabitacion(String numero, int idHotel) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Habitacion> habitaciones = em.createQuery(
                            "SELECT h FROM Habitacion h WHERE h.numero = :numero AND h.hotel.idHotel = :idHotel",
                            Habitacion.class)
                    .setParameter("numero", numero)
                    .setParameter("idHotel", idHotel)
                    .getResultList();
            return habitaciones.isEmpty() ? null : habitaciones.get(0);
        } catch (Exception e) {
            throw new SQLException("Error al obtener la habitación con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public List<Habitacion> obtenerTodasLasHabitaciones() throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT h FROM Habitacion h ORDER BY h.hotel.idHotel, h.numero", Habitacion.class)
                    .getResultList();
        } catch (Exception e) {
            throw new SQLException("Error al listar las habitaciones con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public List<Habitacion> obtenerHabitacionesPorHotel(int idHotel) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT h FROM Habitacion h WHERE h.hotel.idHotel = :idHotel ORDER BY h.numero",
                            Habitacion.class)
                    .setParameter("idHotel", idHotel)
                    .getResultList();
        } catch (Exception e) {
            throw new SQLException("Error al listar las habitaciones del hotel con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    public List<Habitacion> obtenerHabitacionesPorHotelYCategoria(int idHotel, String categoria) throws SQLException {
        String tipoEntidad = switch (categoria) {
            case "Estándar" -> "HabitacionEstandar";
            case "Superior" -> "HabitacionSuperior";
            case "Suite" -> "Suite";
            default -> throw new SQLException("Categoría de habitación no válida: " + categoria);
        };
        EntityManager em = JPAUtil.getEntityManager();
        try {
            String jpql = "SELECT h FROM Habitacion h WHERE h.hotel.idHotel = :idHotel AND TYPE(h) = " + tipoEntidad
                    + " ORDER BY h.numero";
            return em.createQuery(jpql, Habitacion.class)
                    .setParameter("idHotel", idHotel)
                    .getResultList();
        } catch (Exception e) {
            throw new SQLException("Error al filtrar habitaciones por hotel y categoría con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public List<Habitacion> obtenerHabitacionesDisponibles(int idHotel, LocalDate fechaEntrada, LocalDate fechaSalida)
            throws SQLException {
        String sql = "SELECT h.* FROM habitaciones h "
                + "WHERE h.id_hotel = ? "
                + "AND h.id_habitacion NOT IN ("
                + "SELECT rh.id_habitacion FROM reserva_habitacion rh "
                + "INNER JOIN reservas r ON rh.id_reserva = r.id_reserva "
                + "WHERE r.fecha_entrada < ? AND r.fecha_salida > ?) "
                + "ORDER BY h.numero";
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createNativeQuery(sql, Habitacion.class)
                    .setParameter(1, idHotel)
                    .setParameter(2, Date.valueOf(fechaSalida))
                    .setParameter(3, Date.valueOf(fechaEntrada))
                    .getResultList();
        } catch (Exception e) {
            throw new SQLException("Error al buscar habitaciones disponibles con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public List<Habitacion> obtenerHabitacionesPorCapacidad(int idHotel, int cantidadPersonas) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT h FROM Habitacion h WHERE h.hotel.idHotel = :idHotel AND h.capacidad >= :capacidad "
                                    + "ORDER BY h.capacidad, h.numero",
                            Habitacion.class)
                    .setParameter("idHotel", idHotel)
                    .setParameter("capacidad", cantidadPersonas)
                    .getResultList();
        } catch (Exception e) {
            throw new SQLException("Error al filtrar habitaciones por capacidad con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public void actualizarHabitacion(Habitacion habitacion, int idHotel) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            List<Habitacion> resultados = em.createQuery(
                            "SELECT h FROM Habitacion h WHERE h.numero = :numero AND h.hotel.idHotel = :idHotel",
                            Habitacion.class)
                    .setParameter("numero", habitacion.getNumero())
                    .setParameter("idHotel", idHotel)
                    .getResultList();
            if (resultados.isEmpty()) {
                throw new SQLException("No existe la habitación indicada en ese hotel.");
            }
            Habitacion existente = resultados.get(0);
            if (!existente.getClass().equals(habitacion.getClass())) {
                throw new SQLException("No se puede cambiar la categoría de una habitación al actualizarla.");
            }
            existente.setCapacidad(habitacion.getCapacidad());
            existente.setPrecioNoche(habitacion.getPrecioNoche());
            existente.setDetalleExtra(habitacion.getDetalleExtra());
            em.getTransaction().commit();
        } catch (SQLException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new SQLException("Error al actualizar la habitación con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public void eliminarHabitacion(String numero, int idHotel) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            List<Habitacion> resultados = em.createQuery(
                            "SELECT h FROM Habitacion h WHERE h.numero = :numero AND h.hotel.idHotel = :idHotel",
                            Habitacion.class)
                    .setParameter("numero", numero)
                    .setParameter("idHotel", idHotel)
                    .getResultList();
            if (!resultados.isEmpty()) {
                em.remove(resultados.get(0));
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new SQLException("Error al eliminar la habitación con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public List<Habitacion> buscarPorCategoriaStoredProcedure(String categoria) throws SQLException {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            StoredProcedureQuery query = em.createStoredProcedureQuery("BuscarHabitacionesPorCategoria", Habitacion.class);
            query.registerStoredProcedureParameter(1, String.class, ParameterMode.IN);
            query.setParameter(1, categoria);
            List<?> resultados = query.getResultList();
            return resultados.stream().map(Habitacion.class::cast).toList();
        } catch (Exception e) {
            throw new SQLException("Error al buscar habitaciones por categoría con JPA: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }
}
