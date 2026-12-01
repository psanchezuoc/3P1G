package grupofp.dao;

public class JPADAOFactory extends DAOFactory {

    @Override
    public ClienteDAO getClienteDAO() {
        return new ClienteJPADAOImpl(); // Persona 2 (ClienteJPADAOImpl)
    }

    @Override
    public HabitacionDAO getHabitacionDAO() {
        return new HabitacionJPADAOImpl();
    }

    @Override
    public ReservaDAO getReservaDAO() {
        return new ReservaJPADAOImpl(); // Persona 4 (ReservaJPADAOImpl)
    }

    @Override
    public HotelDAO getHotelDAO() { return new HotelJPADAOImpl(); }
}